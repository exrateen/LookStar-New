package dev.lookstar.client.irc;


import dev.lookstar.client.LookStarClient;
import dev.lookstar.client.module.impl.client.IrcModule;
import dev.lookstar.client.service.ClientUserProfile;
import dev.lookstar.client.util.chat.ChatTextFormatter;
import dev.lookstar.client.util.lang.TranslationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import javax.net.ssl.SSLSocketFactory;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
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
    private final java.util.ArrayDeque<String> pendingMessages = new java.util.ArrayDeque<>();

    public void sendChannelMessage(String text) {
        if (joined.get()) {
            sendRaw("PRIVMSG " + CHANNEL + " :" + text);
            return;
        }
        synchronized (pendingMessages) {
            pendingMessages.addLast(text);
        }
    }

    private volatile long lastSendTime;

    /**
     * Отправка сообщения с учётом кулдауна между сообщениями.
     *
     * @return 0, если сообщение принято (отправлено или встало в очередь);
     *         иначе — сколько миллисекунд ещё нужно подождать.
     */
    public long sendChannelMessageWithCooldown(String text, long cooldownMs) {
        long now = System.currentTimeMillis();
        synchronized (this) {
            long wait = cooldownMs - (now - lastSendTime);
            if (wait > 0) {
                return wait;
            }
            lastSendTime = now;
        }
        sendChannelMessage(text);
        return 0L;
    }

    private volatile Socket socket;
    private volatile PrintWriter out;
    private volatile BufferedReader in;
    private String nick;

    private final Minecraft mc = Minecraft.getInstance();

    private ScheduledExecutorService pingExecutor;

    public void start() {
        if (running.get()) return;
        running.set(true);
        joined.set(false);

        pingExecutor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "LookStar-IRC-KeepAlive");
            t.setDaemon(true);
            return t;
        });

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
            sendRaw("PING :keepalive");
        }
    }

    private void connectLoop() {
        while (running.get()) {
            while (running.get() && mc.player == null) {
                sleep();
            }
            if (!running.get()) break;

            nick = buildNick();
            Socket localSocket = null;
            PrintWriter localOut = null;
            BufferedReader localIn = null;

            try {
                SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();

                localSocket = factory.createSocket();
                localSocket.connect(new InetSocketAddress(SERVER, PORT), 5000);
                localSocket.setSoTimeout(30000);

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

            } catch (Exception e) {
                System.err.println("[LookStar-IRC Error] Ошибка сокета (сервер отвалился): " + e.getMessage());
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
                    printSystem(TranslationManager.format("lookstar.irc.reconnect", i));
                }
                sleep();
            }
        }
    }

    private void handle(String raw) {
        if (raw.startsWith("PING ")) {
            sendRaw("PONG " + raw.substring(5));
            return;
        }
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
            synchronized (pendingMessages) {
                String message;
                while ((message = pendingMessages.poll()) != null) {
                    sendRaw("PRIVMSG " + CHANNEL + " :" + message);
                }
            }
            IrcModule module = LookStarClient.getInstance().getModuleRegistry().getModule(IrcModule.class);
            if (module != null && module.isState()) {
                printSystem(TranslationManager.format("lookstar.irc.joined", CHANNEL));
            }
            return;
        }

        if (raw.startsWith("ERROR :") || raw.contains("Closing Link") || raw.contains(" 421 ") || raw.contains(" 437 ")) {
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

    private void sleep() {
        try { Thread.sleep((long) 1000); } catch (Exception ignored) {}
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
            String role = ClientUserProfile.getUserRoleFor(sender);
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