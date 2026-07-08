package dev.lookstar.client.module.impl.client;

import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.event.SubscribeEvent;
import dev.lookstar.client.event.payload.network.ChatSendEvent;
import dev.lookstar.client.module.api.ClientModule;
import dev.lookstar.client.module.api.ModuleCategory;
import dev.lookstar.client.module.api.ModuleMetadata;
import dev.lookstar.client.irc.IrcManager;

@ModuleMetadata(
        name = "IRC",
        description = "Отображение IRC чата разработчиков",
        category = ModuleCategory.CLIENT
)
public class IrcModule extends ClientModule {

    // Лишний BooleanSetting "Auto Reconnect" полностью удален

    @Override
    public void onEnable() {
        IrcManager manager = LookStarClient.getInstance().getIrcManager();
        if (manager.isJoined()) {
            manager.printSystem("Отображение IRC чата включено.");
        } else {
            manager.printSystem("IRC чат активен, ожидание фонового подключения к серверу...");
        }
    }

    @Override
    public void onDisable() {
        LookStarClient.getInstance().getIrcManager().printSystem("Отображение IRC чата выключено.");
    }

    @SubscribeEvent
    public void onChat(ChatSendEvent e) {
        String msg = e.getMessage();
        if (msg == null || !msg.startsWith(".irc ")) return;

        e.cancel();

        IrcManager manager = LookStarClient.getInstance().getIrcManager();
        if (!manager.isJoined()) {
            manager.printSystem("IRC ещё не подключён к серверу.");
            return;
        }

        String text = msg.substring(5);
        manager.sendRaw("PRIVMSG #lookstar-dev :" + text);
        manager.printChat(manager.getNick(), text);
    }
}

//package dev.lookstar.client.module.impl.client;
//
//import dev.lookstar.client.LookStarClient;
//import dev.lookstar.client.event.SubscribeEvent;
//import dev.lookstar.client.event.payload.network.ChatSendEvent;
//import dev.lookstar.client.irc.IrcManager;
//import dev.lookstar.client.module.api.ClientModule;
//import dev.lookstar.client.module.api.ModuleCategory;
//import dev.lookstar.client.module.api.ModuleMetadata;
//import dev.lookstar.client.module.setting.impl.BooleanSetting;
//
//@ModuleMetadata(
//        name = "IRC",
//        description = "IRC чат с автопереподключением",
//        category = ModuleCategory.CLIENT
//)
//public class IrcModule extends ClientModule {
//
//    public final BooleanSetting autoReconnect = new BooleanSetting("Auto Reconnect", true);
//
//    @Override
//    public void onEnable() {
//        IrcManager manager = LookStarClient.getInstance().getIrcManager();
//        if (manager.isJoined()) {
//            manager.printSystem("Отображение IRC чата включено.");
//        } else {
//            manager.printSystem("IRC чат активен, ожидание фонового подключения...");
//        }
//    }
//
//    @Override
//    public void onDisable() {
//        LookStarClient.getInstance().getIrcManager().printSystem("Отображение IRC чата выключено.");
//    }
//
//    @SubscribeEvent
//    public void onChat(ChatSendEvent e) {
//        String msg = e.getMessage();
//        if (msg == null || !msg.startsWith(".irc ")) return;
//
//        e.cancel();
//
//        IrcManager manager = LookStarClient.getInstance().getIrcManager();
//        if (!manager.isJoined()) {
//            manager.printSystem("IRC ещё не подключён к серверу.");
//            return;
//        }
//
//        String text = msg.substring(5);
//        manager.sendRaw("PRIVMSG #lookstar-dev :" + text);
//        manager.printChat(manager.getNick(), text);
//    }
//
//    public boolean tyrannicalIsJoined() {
//        return LookStarClient.getInstance().getIrcManager().isJoined();
//    }
//}
//
////package dev.lookstar.client.module.impl.client;
////
////import dev.lookstar.client.event.SubscribeEvent;
////import dev.lookstar.client.event.payload.network.ChatSendEvent;
////import dev.lookstar.client.module.api.ClientModule;
////import dev.lookstar.client.module.api.ModuleCategory;
////import dev.lookstar.client.module.api.ModuleMetadata;
////import dev.lookstar.client.module.setting.impl.BooleanSetting;
////import dev.lookstar.client.service.ClientUserProfile;
////import dev.lookstar.client.util.chat.ChatTextFormatter;
////
////import net.minecraft.network.chat.Component;
////import net.minecraft.network.chat.MutableComponent;
////
////import java.io.*;
////import java.net.InetSocketAddress;
////import java.net.Socket;
////import java.nio.charset.StandardCharsets;
////import java.util.concurrent.atomic.AtomicBoolean;
////
////import javax.net.ssl.SSLSocketFactory;
////
////@ModuleMetadata(
////        name = "IRC",
////        description = "IRC чат с автопереподключением",
////        category = ModuleCategory.CLIENT
////)
////public class IrcModule extends ClientModule {
////
////    private static final String SERVER = "irc.libera.chat";
////    private static final int PORT = 6697;
////    private static final String CHANNEL = "#lookstar-dev";
////
////    public final BooleanSetting autoReconnect = new BooleanSetting("Auto Reconnect", true);
////
////    private final AtomicBoolean running = new AtomicBoolean(false);
////    private final AtomicBoolean joined = new AtomicBoolean(false);
////
////    private volatile Socket socket;
////    private volatile PrintWriter out;
////    private volatile BufferedReader in;
////
////    private String nick;
////
////    @Override
////    public void onEnable() {
////        start();
////    }
////
////    @Override
////    public void onDisable() {
////        stop();
////    }
////
////    private void start() {
////        if (running.get()) return;
////
////        running.set(true);
////        joined.set(false);
////        nick = buildNick();
////
////        System.out.println("[LookStar-IRC Log] Запуск фонового потока соединения...");
////        Thread worker = new Thread(this::connectLoop, "LookStar-IRC");
////        worker.setDaemon(true);
////        worker.start();
////    }
////
////    private synchronized void stop() {
////        System.out.println("[LookStar-IRC Log] Остановка IRC модуля пользователем.");
////        running.set(false);
////        joined.set(false);
////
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
////            Socket localSocket = null;
////            PrintWriter localOut = null;
////            BufferedReader localIn = null;
////
////            try {
////                System.out.println("[LookStar-IRC Log] Подключение к " + SERVER + ":" + PORT + " SSL...");
////                SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();
////
////                localSocket = factory.createSocket();
////                // 5 секунд на коннект, если сервер лежит — не будем зависать
////                localSocket.connect(new InetSocketAddress(SERVER, PORT), 5000);
////                // Защита от зависания: если 30 секунд от сервера нет данных (даже PING), вылетает SocketTimeoutException
////                localSocket.setSoTimeout(30000);
////
////                localOut = new PrintWriter(new OutputStreamWriter(
////                        localSocket.getOutputStream(),
////                        StandardCharsets.UTF_8
////                ), true);
////
////                localIn = new BufferedReader(new InputStreamReader(
////                        localSocket.getInputStream(),
////                        StandardCharsets.UTF_8
////                ));
////
////                synchronized (this) {
////                    this.socket = localSocket;
////                    this.out = localOut;
////                    this.in = localIn;
////                }
////
////                System.out.println("[LookStar-IRC Log] Авторизация с ником: " + nick);
////                sendRaw("NICK " + nick);
////                sendRaw("USER lookstar 0 * :LookStar Client");
////
////                String line;
////                while (running.get()
////                        && localSocket != null
////                        && !localSocket.isClosed()
////                        && (line = localIn.readLine()) != null) {
////                    handle(line);
////                }
////
////            } catch (Exception e) {
////                // Вместо спама ошибки пишем аккуратный лог в консоль
////                System.err.println("[LookStar-IRC] Соединение потеряно или зависло: " + e.getMessage());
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
////            if (autoReconnect.isEnabled()) {
////                // Красивый обратный отсчет в чате перед реконектом
////                for (int i = 3; i > 0; i--) {
////                    if (!running.get()) return;
////                    printSystem("Переподключение через " + i + " сек...");
////                    sleep(1000);
////                }
////                // Перед новой попыткой сбрасываем ник на базовый (чтобы убрать лишние _____)
////                nick = buildNick();
////            } else {
////                break;
////            }
////        }
////    }
////
////    private void handle(String raw) {
////        if (raw.startsWith("PING ")) {
////            sendRaw("PONG " + raw.substring(5));
////            return;
////        }
////
////        if (raw.contains(" 001 ")) {
////            System.out.println("[LookStar-IRC Log] Успешная регистрация на сервере. Вход в канал " + CHANNEL);
////            sendRaw("JOIN " + CHANNEL);
////            // Сделали тихим (убрали printSystem во внутриигровой чат)
////            return;
////        }
////
////        if (raw.contains(" 433 ")) {
////            nick = nick + "_";
////            System.out.println("[LookStar-IRC Log] Ник занят! Пробуем альтернативный: " + nick);
////            sendRaw("NICK " + nick);
////            return;
////        }
////
////        if (raw.contains(" 366 ")) {
////            joined.set(true);
////            System.out.println("[LookStar-IRC Log] Успешно подключено к каналу " + CHANNEL);
////            printSystem("Подключено к каналу " + CHANNEL); // Оставили только финальный статус в чат
////            return;
////        }
////
////        if (raw.contains("PRIVMSG " + CHANNEL)) {
////            String sender = extractNick(raw);
////            String msg = extractMsg(raw);
////
////            if (sender != null && !sender.equalsIgnoreCase(nick)) {
////                printChat(sender, msg);
////            }
////        }
////    }
////
////    @SubscribeEvent
////    public void onChat(ChatSendEvent e) {
////        String msg = e.getMessage();
////
////        if (msg == null || !msg.startsWith(".irc ")) return;
////
////        e.cancel();
////
////        if (!isState() || !joined.get()) {
////            printSystem("IRC не подключён");
////            return;
////        }
////
////        String text = msg.substring(5);
////
////        sendRaw("PRIVMSG " + CHANNEL + " :" + text);
////        printChat(nick, text);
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
////    private void sleep(long ms) {
////        try { Thread.sleep(ms); } catch (Exception ignored) {}
////    }
////
////    private String extractNick(String raw) {
////        if (!raw.startsWith(":")) return null;
////        int ex = raw.indexOf('!');
////        if (ex == -1) return null;
////        return raw.substring(1, ex);
////    }
////
////    private String extractMsg(String raw) {
////        int idx = raw.indexOf(" :");
////        if (idx == -1) return "";
////        return raw.substring(idx + 2);
////    }
////
////    private void printChat(String sender, String msg) {
////        if (mc.player == null) return;
////
////        mc.execute(() -> {
////            if (mc.player == null) return;
////            String role = ClientUserProfile.getUserRoleFor(sender);
////
////            MutableComponent text = ChatTextFormatter.getClientPrefix()
////                    .append(ChatTextFormatter.formatRole(role))
////                    .append(Component.literal(" | ").withStyle(net.minecraft.ChatFormatting.DARK_GRAY))
////                    .append(Component.literal(ChatTextFormatter.formatNick(sender) + ": ").withStyle(net.minecraft.ChatFormatting.GRAY))
////                    .append(Component.literal(msg).withStyle(net.minecraft.ChatFormatting.WHITE));
////
////            mc.player.displayClientMessage(text, false);
////        });
////    }
////
////    private void printSystem(String msg) {
////        System.out.println("[LookStar-IRC SystemMessage] " + msg);
////
////        if (mc.player == null) return;
////
////        mc.execute(() -> {
////            if (mc.player == null) return;
////            MutableComponent text = ChatTextFormatter.getClientPrefix()
////                    .append(Component.literal(msg).withStyle(net.minecraft.ChatFormatting.GRAY)); // Сделали цвет системных сообщений помягче
////
////            mc.player.displayClientMessage(text, false);
////        });
////    }
////
////    private String buildNick() {
////        String name = mc.player != null
////                ? mc.player.getGameProfile().name()
////                : "LookStarUser";
////
////        name = name.replaceAll("[^a-zA-Z0-9_]", "_");
////
////        if (name.length() > 16) {
////            name = name.substring(0, 16);
////        }
////
////        return name;
////    }
////}
////
//////package dev.lookstar.client.module.impl.client;
//////
//////import dev.lookstar.client.event.SubscribeEvent;
//////import dev.lookstar.client.event.payload.network.ChatSendEvent;
//////import dev.lookstar.client.module.api.ClientModule;
//////import dev.lookstar.client.module.api.ModuleCategory;
//////import dev.lookstar.client.module.api.ModuleMetadata;
//////import dev.lookstar.client.module.setting.impl.BooleanSetting;
//////import dev.lookstar.client.service.ClientUserProfile;
//////import dev.lookstar.client.util.chat.ChatTextFormatter;
//////
//////import net.minecraft.network.chat.Component;
//////import net.minecraft.network.chat.MutableComponent;
//////
//////import java.io.*;
//////import java.net.InetSocketAddress;
//////import java.net.Socket;
//////import java.nio.charset.StandardCharsets;
//////import java.util.concurrent.atomic.AtomicBoolean;
//////
//////import javax.net.ssl.SSLSocketFactory;
//////
//////@ModuleMetadata(
//////        name = "IRC",
//////        description = "IRC чат с автопереподключением",
//////        category = ModuleCategory.CLIENT
//////)
//////public class IrcModule extends ClientModule {
//////
//////    private static final String SERVER = "irc.libera.chat";
//////    private static final int PORT = 6697;
//////    private static final String CHANNEL = "#lookstar-dev";
//////
//////    public final BooleanSetting autoReconnect = new BooleanSetting("Auto Reconnect", true);
//////
//////    private final AtomicBoolean running = new AtomicBoolean(false);
//////    private final AtomicBoolean joined = new AtomicBoolean(false);
//////
//////    // Глобальные переменные используются ТОЛЬКО для отправки сообщений (sendRaw)
//////    private volatile Socket socket;
//////    private volatile PrintWriter out;
//////    private volatile BufferedReader in;
//////
//////    private String nick;
//////
//////    @Override
//////    public void onEnable() {
//////        start();
//////    }
//////
//////    @Override
//////    public void onDisable() {
//////        stop();
//////    }
//////
//////    private void start() {
//////        if (running.get()) return;
//////
//////        running.set(true);
//////        joined.set(false);
//////        nick = buildNick();
//////
//////        System.out.println("[LookStar-IRC Log] Запуск фонового потока соединения...");
//////        Thread worker = new Thread(this::connectLoop, "LookStar-IRC");
//////        worker.setDaemon(true);
//////        worker.start();
//////    }
//////
//////    private synchronized void stop() {
//////        System.out.println("[LookStar-IRC Log] Остановка IRC модуля пользователем.");
//////        running.set(false);
//////        joined.set(false);
//////
//////        sendRaw("QUIT :LookStar Client");
//////
//////        // Агрессивно закрываем текущий сокет, чтобы выбить поток из readLine()
//////        try {
//////            if (socket != null) socket.close();
//////        } catch (Exception ignored) {}
//////
//////        socket = null;
//////        out = null;
//////        in = null;
//////    }
//////
//////    private void connectLoop() {
//////        while (running.get()) {
//////            // Изолированные локальные переменные конкретно для этого круга цикла/потока
//////            Socket localSocket = null;
//////            PrintWriter localOut = null;
//////            BufferedReader localIn = null;
//////
//////            try {
//////                System.out.println("[LookStar-IRC Log] Подключение к " + SERVER + ":" + PORT + " SSL...");
//////                SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();
//////
//////                localSocket = factory.createSocket();
//////                localSocket.connect(new InetSocketAddress(SERVER, PORT), 8000);
//////                localSocket.setSoTimeout(240000);
//////
//////                localOut = new PrintWriter(new OutputStreamWriter(
//////                        localSocket.getOutputStream(),
//////                        StandardCharsets.UTF_8
//////                ), true);
//////
//////                localIn = new BufferedReader(new InputStreamReader(
//////                        localSocket.getInputStream(),
//////                        StandardCharsets.UTF_8
//////                ));
//////
//////                // Публикуем ссылки для sendRaw строго в синхронизированном блоке
//////                synchronized (this) {
//////                    this.socket = localSocket;
//////                    this.out = localOut;
//////                    this.in = localIn;
//////                }
//////
//////                System.out.println("[LookStar-IRC Log] Авторизация с ником: " + nick);
//////                sendRaw("NICK " + nick);
//////                sendRaw("USER lookstar 0 * :LookStar Client");
//////
//////                String line;
//////                while (running.get()
//////                        && localSocket != null
//////                        && !localSocket.isClosed()
//////                        && (line = localIn.readLine()) != null) {
//////                    handle(line);
//////                }
//////
//////            } catch (Exception e) {
//////                printSystem("IRC error: " + e.getMessage());
//////                System.err.println("[LookStar-IRC Exception StackTrace]:");
//////                e.printStackTrace();
//////            }
//////
//////            joined.set(false);
//////
//////            // Закрываем именно наш локальный сокет
//////            try {
//////                if (localSocket != null) localSocket.close();
//////            } catch (Exception ignored) {}
//////
//////            // Чистим глобальные переменные только если они до сих пор принадлежат текущему потоку!
//////            synchronized (this) {
//////                if (this.socket == localSocket) this.socket = null;
//////                if (this.out == localOut) this.out = null;
//////                if (this.in == localIn) this.in = null;
//////            }
//////
//////            if (!running.get()) break;
//////
//////            if (autoReconnect.isEnabled()) {
//////                sleep(3000);
//////            } else {
//////                break;
//////            }
//////        }
//////    }
//////
//////    private void handle(String raw) {
//////        if (raw.startsWith("PING ")) {
//////            sendRaw("PONG " + raw.substring(5));
//////            return;
//////        }
//////
//////        if (raw.contains(" 001 ")) {
//////            System.out.println("[LookStar-IRC Log] Успешная регистрация на сервере. Вход в канал " + CHANNEL);
//////            sendRaw("JOIN " + CHANNEL);
//////            printSystem("Authenticated · connecting to channel");
//////            return;
//////        }
//////
//////        if (raw.contains(" 433 ")) {
//////            nick = nick + "_";
//////            System.out.println("[LookStar-IRC Log] Ник занят! Пробуем альтернативный: " + nick);
//////            sendRaw("NICK " + nick);
//////            return;
//////        }
//////
//////        if (raw.contains(" 366 ")) {
//////            joined.set(true);
//////            System.out.println("[LookStar-IRC Log] Успешно подключено к каналу " + CHANNEL + ". Статус обновлен на TRUE.");
//////            printSystem("Connected · " + CHANNEL);
//////            return;
//////        }
//////
//////        if (raw.contains("PRIVMSG " + CHANNEL)) {
//////            String sender = extractNick(raw);
//////            String msg = extractMsg(raw);
//////
//////            if (sender != null && !sender.equalsIgnoreCase(nick)) {
//////                printChat(sender, msg);
//////            }
//////        }
//////    }
//////
//////    @SubscribeEvent
//////    public void onChat(ChatSendEvent e) {
//////        String msg = e.getMessage();
//////
//////        if (msg == null || !msg.startsWith(".irc ")) return;
//////
//////        e.cancel();
//////
//////        if (!isState() || !joined.get()) {
//////            printSystem("IRC не подключён");
//////            return;
//////        }
//////
//////        String text = msg.substring(5);
//////
//////        sendRaw("PRIVMSG " + CHANNEL + " :" + text);
//////        printChat(nick, text);
//////    }
//////
//////    public void sendRaw(String line) {
//////        PrintWriter currentOut = this.out;
//////        if (currentOut != null) {
//////            currentOut.println(line);
//////        }
//////    }
//////
//////    public boolean isJoined() {
//////        return joined.get();
//////    }
//////
//////    private void sleep(long ms) {
//////        try { Thread.sleep(ms); } catch (Exception ignored) {}
//////    }
//////
//////    private String extractNick(String raw) {
//////        if (!raw.startsWith(":")) return null;
//////        int ex = raw.indexOf('!');
//////        if (ex == -1) return null;
//////        return raw.substring(1, ex);
//////    }
//////
//////    private String extractMsg(String raw) {
//////        int idx = raw.indexOf(" :");
//////        if (idx == -1) return "";
//////        return raw.substring(idx + 2);
//////    }
//////
//////    private void printChat(String sender, String msg) {
//////        if (mc.player == null) return;
//////
//////        // Перенаправляем выполнение рендера чата в Main Thread Майнкрафта
//////        mc.execute(() -> {
//////            if (mc.player == null) return;
//////            String role = ClientUserProfile.getUserRoleFor(sender);
//////
//////            MutableComponent text = ChatTextFormatter.getClientPrefix()
//////                    .append(ChatTextFormatter.formatRole(role))
//////                    .append(Component.literal(" | ").withStyle(net.minecraft.ChatFormatting.DARK_GRAY))
//////                    .append(Component.literal(ChatTextFormatter.formatNick(sender) + ": ").withStyle(net.minecraft.ChatFormatting.GRAY))
//////                    .append(Component.literal(msg).withStyle(net.minecraft.ChatFormatting.WHITE));
//////
//////            mc.player.displayClientMessage(text, false);
//////        });
//////    }
//////
//////    private void printSystem(String msg) {
//////        System.out.println("[LookStar-IRC SystemMessage] " + msg);
//////
//////        if (mc.player == null) return;
//////
//////        // Перенаправляем выполнение в Main Thread Майнкрафта
//////        mc.execute(() -> {
//////            if (mc.player == null) return;
//////            MutableComponent text = ChatTextFormatter.getClientPrefix()
//////                    .append(Component.literal(msg).withStyle(net.minecraft.ChatFormatting.RED));
//////
//////            mc.player.displayClientMessage(text, false);
//////        });
//////    }
//////
//////    private String buildNick() {
//////        String name = mc.player != null
//////                ? mc.player.getGameProfile().name()
//////                : "LookStarUser";
//////
//////        name = name.replaceAll("[^a-zA-Z0-9_]", "_");
//////
//////        if (name.length() > 16) {
//////            name = name.substring(0, 16);
//////        }
//////
//////        return name;
//////    }
//////}