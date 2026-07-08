package dev.lookstar.client.irc;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.module.impl.client.IrcModule;
import dev.lookstar.client.util.chat.ChatTextFormatter;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import javax.net.ssl.SSLSocketFactory;
import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public class IrcManager {

    private static final String SERVER = "irc.libera.chat";
    private static final int PORT = 6697;
    private static final String CHANNEL = "#lookstar-dev";

    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicBoolean joined = new AtomicBoolean(false);

    private volatile Socket socket;
    private volatile PrintWriter out;
    private volatile BufferedReader in;
    private String nick;

    private final Minecraft mc = Minecraft.getInstance();

    // Пингатор для поддержания соединения активным
    private ScheduledExecutorService pingExecutor;

    public void start() {
        if (running.get()) return;
        running.set(true);
        joined.set(false);

        // Запуск планировщика для Keep-Alive пингов
        pingExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "LookStar-IRC-KeepAlive");
            t.setDaemon(true);
            return t;
        });

        // Каждые 15 секунд отправляем серверу пинг, чтобы сбрасывать 30-секундный сокет-таймаут
        pingExecutor.scheduleAtFixedRate(this::sendKeepAlive, 15, 15, TimeUnit.SECONDS);

        Thread worker = new Thread(this::connectLoop, "LookStar-IRC-Service");
        worker.setDaemon(true);
        worker.start();
    }

    public synchronized void stop() {
        running.set(false);
        joined.set(false);

        if (pingExecutor != null) {
            pingExecutor.shutdownNow();
            pingExecutor = null;
        }

        sendRaw("QUIT :LookStar Client");

        try {
            if (socket != null) socket.close();
        } catch (Exception ignored) {}

        socket = null;
        out = null;
        in = null;
    }

    public void forceReconnect() {
        Thread reconnectThread = new Thread(() -> {
            stop();
            try { Thread.sleep(500); } catch (InterruptedException ignored) {}
            start();
        }, "LookStar-IRC-ManualReconnect");
        reconnectThread.setDaemon(true);
        reconnectThread.start();
    }

    private void sendKeepAlive() {
        if (running.get() && joined.get() && socket != null && !socket.isClosed()) {
            // Отправляем обычный IRC PING со случайным флагом, сервер ответит нам PONG, и сокет обновит время ожидания
            sendRaw("PING :keepalive");
        }
    }

    private void connectLoop() {
        while (running.get()) {
            while (running.get() && mc.player == null) {
                sleep(1000);
            }
            if (!running.get()) break;

            nick = buildNick();
            Socket localSocket = null;
            PrintWriter localOut = null;
            BufferedReader localIn = null;
            boolean shouldReconnect = false;

            try {
                System.out.println("[LookStar-IRC] Фоновое подключение к " + SERVER + ":" + PORT);
                SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();

                localSocket = factory.createSocket();
                localSocket.connect(new InetSocketAddress(SERVER, PORT), 5000);
                localSocket.setSoTimeout(30000); // 30 секунд железно сбрасываются при отправке/получении пакетов

                localOut = new PrintWriter(new OutputStreamWriter(localSocket.getOutputStream(), StandardCharsets.UTF_8), true);
                localIn = new BufferedReader(new InputStreamReader(localSocket.getInputStream(), StandardCharsets.UTF_8));

                synchronized (this) {
                    this.socket = localSocket;
                    this.out = localOut;
                    this.in = localIn;
                }

                sendRaw("NICK " + nick);
                sendRaw("USER lookstar 0 * :LookStar Client");

                String line;
                while (running.get() && !localSocket.isClosed() && (line = localIn.readLine()) != null) {
                    handle(line);
                }

                shouldReconnect = true;

            } catch (Exception e) {
                System.err.println("[LookStar-IRC Error] Ошибка сокета (сервер отвалился): " + e.getMessage());
                shouldReconnect = true;
            }

            joined.set(false);

            try {
                if (localSocket != null) localSocket.close();
            } catch (Exception ignored) {}

            synchronized (this) {
                if (this.socket == localSocket) this.socket = null;
                if (this.out == localOut) this.out = null;
                if (this.in == localIn) this.in = null;
            }

            if (!running.get()) break;

            IrcModule module = LookStarClient.getInstance().getModuleRegistry().getModule(IrcModule.class);

            for (int i = 3; i > 0; i--) {
                if (!running.get()) return;
                if (module != null && module.isState()) {
                    printSystem("Сервер недоступен. Переподключение через " + i + " сек...");
                }
                sleep(1000);
            }
        }
    }

    private void handle(String raw) {
        // Ответ на пинг от сервера (если сервер сам решит проверить нас)
        if (raw.startsWith("PING ")) {
            sendRaw("PONG " + raw.substring(5));
            return;
        }
        // Ответ сервера на НАШ keep-alive пинг (сервер возвращает PONG :keepalive)
        if (raw.startsWith("PONG ")) {
            return;
        }
        if (raw.contains(" 001 ")) {
            sendRaw("JOIN " + CHANNEL);
            return;
        }
        if (raw.contains(" 433 ")) {
            nick = nick + "_";
            sendRaw("NICK " + nick);
            return;
        }
        if (raw.contains(" 366 ")) {
            joined.set(true);
            IrcModule module = LookStarClient.getInstance().getModuleRegistry().getModule(IrcModule.class);
            if (module != null && module.isState()) {
                printSystem("Подключено к каналу " + CHANNEL);
            }
            return;
        }

        if (raw.startsWith("ERROR :") || raw.contains("Closing Link") || raw.contains(" 421 ") || raw.contains(" 437 ")) {
            System.out.println("[LookStar-IRC] Сервер разорвал соединение (Фулл / Лимит): " + raw);
            try { if (socket != null) socket.close(); } catch (Exception ignored) {}
            return;
        }

        if (raw.contains("PRIVMSG " + CHANNEL)) {
            String sender = extractNick(raw);
            String msg = extractMsg(raw);

            if (sender != null && !sender.equalsIgnoreCase(nick)) {
                IrcModule module = LookStarClient.getInstance().getModuleRegistry().getModule(IrcModule.class);
                if (module != null && module.isState()) {
                    printChat(sender, msg);
                }
            }
        }
    }

    public void sendRaw(String line) {
        PrintWriter currentOut = this.out;
        if (currentOut != null) {
            currentOut.println(line);
        }
    }

    public boolean isJoined() {
        return joined.get();
    }

    public String getNick() {
        return this.nick != null ? this.nick : buildNick();
    }

    private void sleep(long ms) {
        try { Thread.sleep(ms); } catch (Exception ignored) {}
    }

    private String extractNick(String raw) {
        if (!raw.startsWith(":")) return null;
        int ex = raw.indexOf('!');
        return ex == -1 ? null : raw.substring(1, ex);
    }

    private String extractMsg(String raw) {
        int idx = raw.indexOf(" :");
        return idx == -1 ? "" : raw.substring(idx + 2);
    }

    public void printChat(String sender, String msg) {
        if (mc.player == null) return;
        mc.execute(() -> {
            if (mc.player == null) return;
            String role = dev.lookstar.client.service.ClientUserProfile.getUserRoleFor(sender);
            MutableComponent text = ChatTextFormatter.getClientPrefix()
                    .append(ChatTextFormatter.formatRole(role))
                    .append(Component.literal(" | ").withStyle(net.minecraft.ChatFormatting.DARK_GRAY))
                    .append(Component.literal(ChatTextFormatter.formatNick(sender) + ": ").withStyle(net.minecraft.ChatFormatting.GRAY))
                    .append(Component.literal(msg).withStyle(net.minecraft.ChatFormatting.WHITE));
            mc.player.displayClientMessage(text, false);
        });
    }

    public void printSystem(String msg) {
        if (mc.player == null) return;
        mc.execute(() -> {
            if (mc.player == null) return;
            MutableComponent text = ChatTextFormatter.getClientPrefix()
                    .append(Component.literal(msg).withStyle(net.minecraft.ChatFormatting.GRAY));
            mc.player.displayClientMessage(text, false);
        });
    }

    private String buildNick() {
        String name = mc.player != null ? mc.player.getGameProfile().name() : "LookStarUser";
        name = name.replaceAll("[^a-zA-Z0-9_]", "_");
        return name.length() > 16 ? name.substring(0, 16) : name;
    }
}

//package dev.lookstar.client.irc;
//
//import dev.lookstar.client.LookStarClient;
//import dev.lookstar.client.module.impl.client.IrcModule;
//import dev.lookstar.client.util.chat.ChatTextFormatter;
//import net.minecraft.client.Minecraft;
//import net.minecraft.network.chat.Component;
//import net.minecraft.network.chat.MutableComponent;
//
//import javax.net.ssl.SSLSocketFactory;
//import java.io.*;
//import java.net.InetSocketAddress;
//import java.net.Socket;
//import java.nio.charset.StandardCharsets;
//import java.util.concurrent.atomic.AtomicBoolean;
//
//public class IrcManager {
//
//    private static final String SERVER = "irc.libera.chat";
//    private static final int PORT = 6697;
//    private static final String CHANNEL = "#lookstar-dev";
//
//    private final AtomicBoolean running = new AtomicBoolean(false);
//    private final AtomicBoolean joined = new AtomicBoolean(false);
//
//    private volatile Socket socket;
//    private volatile PrintWriter out;
//    private volatile BufferedReader in;
//    private String nick;
//
//    private final Minecraft mc = Minecraft.getInstance();
//
//    public void start() {
//        if (running.get()) return;
//        running.set(true);
//        joined.set(false);
//
//        Thread worker = new Thread(this::connectLoop, "LookStar-IRC-Service");
//        worker.setDaemon(true);
//        worker.start();
//    }
//
//    public synchronized void stop() {
//        running.set(false);
//        joined.set(false);
//        sendRaw("QUIT :LookStar Client");
//
//        try {
//            if (socket != null) socket.close();
//        } catch (Exception ignored) {}
//
//        socket = null;
//        out = null;
//        in = null;
//    }
//
//    // Метод для безопасного перезапуска ИЗ ЛЮБОГО ПОТОКА (команда больше не вешает майн)
//    public void forceReconnect() {
//        Thread reconnectThread = new Thread(() -> {
//            stop();
//            // Небольшая пауза в фоне, чтобы сокет успел закрыться в ОС
//            try { Thread.sleep(500); } catch (InterruptedException ignored) {}
//            start();
//        }, "LookStar-IRC-ManualReconnect");
//        reconnectThread.setDaemon(true);
//        reconnectThread.start();
//    }
//
//    private void connectLoop() {
//        while (running.get()) {
//            // Ждём появления игрока, чтобы забрать ник
//            while (running.get() && mc.player == null) {
//                sleep(1000);
//            }
//            if (!running.get()) break;
//
//            nick = buildNick();
//            Socket localSocket = null;
//            PrintWriter localOut = null;
//            BufferedReader localIn = null;
//            boolean shouldReconnect = false; // Флаг: упал ли сервер
//
//            try {
//                System.out.println("[LookStar-IRC] Фоновое подключение к " + SERVER + ":" + PORT);
//                SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();
//
//                localSocket = factory.createSocket();
//                localSocket.connect(new InetSocketAddress(SERVER, PORT), 5000);
//                localSocket.setSoTimeout(30000); // Защита от зависания (30 сек)
//
//                localOut = new PrintWriter(new OutputStreamWriter(localSocket.getOutputStream(), StandardCharsets.UTF_8), true);
//                localIn = new BufferedReader(new InputStreamReader(localSocket.getInputStream(), StandardCharsets.UTF_8));
//
//                synchronized (this) {
//                    this.socket = localSocket;
//                    this.out = localOut;
//                    this.in = localIn;
//                }
//
//                sendRaw("NICK " + nick);
//                sendRaw("USER lookstar 0 * :LookStar Client");
//
//                String line;
//                while (running.get() && localSocket != null && !localSocket.isClosed() && (line = localIn.readLine()) != null) {
//                    handle(line);
//                }
//
//                // Если поток вышел из цикла readLine() нормально (вернулся null) — сервер закрыл поток соединения
//                shouldReconnect = true;
//
//            } catch (Exception e) {
//                System.err.println("[LookStar-IRC Error] Ошибка сокета (сервер отвалился): " + e.getMessage());
//                shouldReconnect = true; // Исключение сокета (Timeout, Connection Reset) означает, что сервер упал
//            }
//
//            joined.set(false);
//
//            try {
//                if (localSocket != null) localSocket.close();
//            } catch (Exception ignored) {}
//
//            synchronized (this) {
//                if (this.socket == localSocket) this.socket = null;
//                if (this.out == localOut) this.out = null;
//                if (this.in == localIn) this.in = null;
//            }
//
//            if (!running.get()) break;
//
//            // Реконект СТРОГО в случае падения сервера/соединения
//            if (shouldReconnect) {
//                IrcModule module = LookStarClient.getInstance().getModuleRegistry().getModule(IrcModule.class);
//
//                // Отсчет идет внутри фонового потока, Майнкрафт больше не виснет!
//                for (int i = 3; i > 0; i--) {
//                    if (!running.get()) return;
//                    if (module != null && module.isState()) {
//                        printSystem("Сервер недоступен. Переподключение через " + i + " сек...");
//                    }
//                    sleep(1000);
//                }
//            } else {
//                // Если мы вышли не из-за ошибки (например вызвали stop() вручную), выходим из цикла
//                break;
//            }
//        }
//    }
//
//    private void handle(String raw) {
//        if (raw.startsWith("PING ")) {
//            sendRaw("PONG " + raw.substring(5));
//            return;
//        }
//        if (raw.contains(" 001 ")) {
//            sendRaw("JOIN " + CHANNEL);
//            return;
//        }
//        if (raw.contains(" 433 ")) { // Ник занят
//            nick = nick + "_";
//            sendRaw("NICK " + nick);
//            return;
//        }
//        if (raw.contains(" 366 ")) {
//            joined.set(true);
//            IrcModule module = LookStarClient.getInstance().getModuleRegistry().getModule(IrcModule.class);
//            if (module != null && module.isState()) {
//                printSystem("Подключено к каналу " + CHANNEL);
//            }
//            return;
//        }
//
//        // Обработка ошибок переполнения сервера (ошибки IRC 421, 422, 437, 439, или KILL/ERROR)
//        if (raw.startsWith("ERROR :") || raw.contains("Closing Link") || raw.contains(" 421 ") || raw.contains(" 437 ")) {
//            System.out.println("[LookStar-IRC] Сервер разорвал соединение (Фулл / Лимит): " + raw);
//            // Принудительно закрываем сокет, чтобы сработал блок реконекта в цикле
//            try { if (socket != null) socket.close(); } catch (Exception ignored) {}
//            return;
//        }
//
//        if (raw.contains("PRIVMSG " + CHANNEL)) {
//            String sender = extractNick(raw);
//            String msg = extractMsg(raw);
//
//            if (sender != null && !sender.equalsIgnoreCase(nick)) {
//                IrcModule module = LookStarClient.getInstance().getModuleRegistry().getModule(IrcModule.class);
//                if (module != null && module.isState()) {
//                    printChat(sender, msg);
//                }
//            }
//        }
//    }
//
//    public void sendRaw(String line) {
//        PrintWriter currentOut = this.out;
//        if (currentOut != null) {
//            currentOut.println(line);
//        }
//    }
//
//    public boolean isJoined() {
//        return joined.get();
//    }
//
//    public String getNick() {
//        return this.nick != null ? this.nick : buildNick();
//    }
//
//    private void sleep(long ms) {
//        try { Thread.sleep(ms); } catch (Exception ignored) {}
//    }
//
//    private String extractNick(String raw) {
//        if (!raw.startsWith(":")) return null;
//        int ex = raw.indexOf('!');
//        return ex == -1 ? null : raw.substring(1, ex);
//    }
//
//    private String extractMsg(String raw) {
//        int idx = raw.indexOf(" :");
//        return idx == -1 ? "" : raw.substring(idx + 2);
//    }
//
//    public void printChat(String sender, String msg) {
//        if (mc.player == null) return;
//        mc.execute(() -> {
//            if (mc.player == null) return;
//            String role = dev.lookstar.client.service.ClientUserProfile.getUserRoleFor(sender);
//            MutableComponent text = ChatTextFormatter.getClientPrefix()
//                    .append(ChatTextFormatter.formatRole(role))
//                    .append(Component.literal(" | ").withStyle(net.minecraft.ChatFormatting.DARK_GRAY))
//                    .append(Component.literal(ChatTextFormatter.formatNick(sender) + ": ").withStyle(net.minecraft.ChatFormatting.GRAY))
//                    .append(Component.literal(msg).withStyle(net.minecraft.ChatFormatting.WHITE));
//            mc.player.displayClientMessage(text, false);
//        });
//    }
//
//    public void printSystem(String msg) {
//        if (mc.player == null) return;
//        mc.execute(() -> {
//            if (mc.player == null) return;
//            MutableComponent text = ChatTextFormatter.getClientPrefix()
//                    .append(Component.literal(msg).withStyle(net.minecraft.ChatFormatting.GRAY));
//            mc.player.displayClientMessage(text, false);
//        });
//    }
//
//    private String buildNick() {
//        String name = mc.player != null ? mc.player.getGameProfile().name() : "LookStarUser";
//        name = name.replaceAll("[^a-zA-Z0-9_]", "_");
//        return name.length() > 16 ? name.substring(0, 16) : name;
//    }
//}
//
////package dev.lookstar.client.irc;
////
////import java.util.concurrent.atomic.AtomicBoolean;
////import dev.lookstar.client.LookStarClient;
////import dev.lookstar.client.module.impl.client.IrcModule;
////import dev.lookstar.client.service.ClientUserProfile;
////import dev.lookstar.client.util.chat.ChatTextFormatter;
////import net.minecraft.client.Minecraft;
////import net.minecraft.network.chat.Component;
////import net.minecraft.network.chat.MutableComponent;
////
////import javax.net.ssl.SSLSocketFactory;
////import java.io.*;
////import java.net.InetSocketAddress;
////import java.net.Socket;
////import java.nio.charset.StandardCharsets;
////
/////**
//// * Автор exrateen
//// * Дата создания: 25.06.2026, в 21:14
//// */
////public class IrcManager {
////
////    private static final String SERVER = "irc.libera.chat";
////    private static final int PORT = 6697;
////    private static final String CHANNEL = "#lookstar-dev";
////
////    private final AtomicBoolean running = new AtomicBoolean(false);
////    private final AtomicBoolean joined = new AtomicBoolean(false);
////
////    private volatile Socket socket;
////    private volatile PrintWriter out;
////    private volatile BufferedReader in;
////    private String nick;
////
////    private final Minecraft mc = Minecraft.getInstance();
////
////    public void start() {
////        if (running.get()) return;
////        running.set(true);
////        joined.set(false);
////
////        Thread worker = new Thread(this::connectLoop, "LookStar-IRC-Service");
////        worker.setDaemon(true);
////        worker.start();
////    }
////
////    public synchronized void stop() {
////        running.set(false);
////        joined.set(false);
////        sendRaw("QUIT :LookStar Client");
////
////        try {
////            if (socket != null) socket.close();
////        } catch (Exception ignored) {}
////
////        socket = null;
////        out = null;
////        in = null;
////    }
////
////    private void connectLoop() {
////        while (running.get()) {
////            // Ждём, пока игрок зайдет на сервер или в одиночную игру, чтобы получить реальный никнейм
////            while (running.get() && mc.player == null) {
////                sleep(1000);
////            }
////            if (!running.get()) break;
////
////            nick = buildNick();
////            Socket localSocket = null;
////            PrintWriter localOut = null;
////            BufferedReader localIn = null;
////
////            try {
////                System.out.println("[LookStar-IRC] Авто-подключение к " + SERVER + ":" + PORT);
////                SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();
////
////                localSocket = factory.createSocket();
////                localSocket.connect(new InetSocketAddress(SERVER, PORT), 5000);
////                localSocket.setSoTimeout(30000); // 30 секунд таймаут на зависание
////
////                localOut = new PrintWriter(new OutputStreamWriter(localSocket.getOutputStream(), StandardCharsets.UTF_8), true);
////                localIn = new BufferedReader(new InputStreamReader(localSocket.getInputStream(), StandardCharsets.UTF_8));
////
////                synchronized (this) {
////                    this.socket = localSocket;
////                    this.out = localOut;
////                    this.in = localIn;
////                }
////
////                sendRaw("NICK " + nick);
////                sendRaw("USER lookstar 0 * :LookStar Client");
////
////                String line;
////                while (running.get() && localSocket != null && !localSocket.isClosed() && (line = localIn.readLine()) != null) {
////                    handle(line);
////                }
////
////            } catch (Exception e) {
////                System.err.println("[LookStar-IRC Exception]: " + e.getMessage());
////            }
////
////            joined.set(false);
////
////            try {
////                if (localSocket != null) localSocket.close();
////            } catch (Exception ignored) {}
////
////            synchronized (this) {
////                if (this.socket == localSocket) this.socket = null;
////                if (this.out == localOut) this.out = null;
////                if (this.in == localIn) this.in = null;
////            }
////
////            if (!running.get()) break;
////
////            // Проверяем настройку авто-реконекта из модуля
////            IrcModule module = LookStarClient.getInstance().getModuleRegistry().getModule(IrcModule.class);
////            if (module != null && module.autoReconnect.isEnabled()) {
////                for (int i = 3; i > 0; i--) {
////                    if (!running.get()) return;
////                    // Пишем обратный отсчет только если модуль включен пользователем
////                    if (module.isState()) {
////                        printSystem("Переподключение через " + i + " сек...");
////                    }
////                    sleep(1000);
////                }
////            } else {
////                sleep(5000); // Обычная пауза, если авто-реконект отключен
////            }
////        }
////    }
////
////    private void handle(String raw) {
////        if (raw.startsWith("PING ")) {
////            sendRaw("PONG " + raw.substring(5));
////            return;
////        }
////        if (raw.contains(" 001 ")) {
////            sendRaw("JOIN " + CHANNEL);
////            return;
////        }
////        if (raw.contains(" 433 ")) {
////            nick = nick + "_";
////            sendRaw("NICK " + nick);
////            return;
////        }
////        if (raw.contains(" 366 ")) {
////            joined.set(true);
////            IrcModule module = LookStarClient.getInstance().getModuleRegistry().getModule(IrcModule.class);
////            if (module != null && module.isState()) {
////                printSystem("Подключено к каналу " + CHANNEL);
////            }
////            return;
////        }
////        if (raw.contains("PRIVMSG " + CHANNEL)) {
////            String sender = extractNick(raw);
////            String msg = extractMsg(raw);
////
////            if (sender != null && !sender.equalsIgnoreCase(nick)) {
////                IrcModule module = LookStarClient.getInstance().getModuleRegistry().getModule(IrcModule.class);
////                // Выводим в чат только если сам модуль IRC активен в GUI/клиенте
////                if (module != null && module.isState()) {
////                    printChat(sender, msg);
////                }
////            }
////        }
////    }
////
////    public void sendRaw(String line) {
////        PrintWriter currentOut = this.out;
////        if (currentOut != null) {
////            currentOut.println(line);
////        }
////    }
////
////    public boolean isJoined() {
////        return joined.get();
////    }
////
////    public String getNick() {
////        return this.nick != null ? this.nick : buildNick();
////    }
////
////    private void sleep(long ms) {
////        try { Thread.sleep(ms); } catch (Exception ignored) {}
////    }
////
////    private String extractNick(String raw) {
////        if (!raw.startsWith(":")) return null;
////        int ex = raw.indexOf('!');
////        return ex == -1 ? null : raw.substring(1, ex);
////    }
////
////    private String extractMsg(String raw) {
////        int idx = raw.indexOf(" :");
////        return idx == -1 ? "" : raw.substring(idx + 2);
////    }
////
////    public void printChat(String sender, String msg) {
////        if (mc.player == null) return;
////        mc.execute(() -> {
////            if (mc.player == null) return;
////            String role = ClientUserProfile.getUserRoleFor(sender);
////            MutableComponent text = ChatTextFormatter.getClientPrefix()
////                    .append(ChatTextFormatter.formatRole(role))
////                    .append(Component.literal(" | ").withStyle(net.minecraft.ChatFormatting.DARK_GRAY))
////                    .append(Component.literal(ChatTextFormatter.formatNick(sender) + ": ").withStyle(net.minecraft.ChatFormatting.GRAY))
////                    .append(Component.literal(msg).withStyle(net.minecraft.ChatFormatting.WHITE));
////            mc.player.displayClientMessage(text, false);
////        });
////    }
////
////    public void printSystem(String msg) {
////        if (mc.player == null) return;
////        mc.execute(() -> {
////            if (mc.player == null) return;
////            MutableComponent text = ChatTextFormatter.getClientPrefix()
////                    .append(Component.literal(msg).withStyle(net.minecraft.ChatFormatting.GRAY));
////            mc.player.displayClientMessage(text, false);
////        });
////    }
////
////    private String buildNick() {
////        String name = mc.player != null ? mc.player.getGameProfile().name() : "LookStarUser";
////        name = name.replaceAll("[^a-zA-Z0-9_]", "_");
////        return name.length() > 16 ? name.substring(0, 16) : name;
////    }
////}