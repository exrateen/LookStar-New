//package dev.lookstar.client.util.player;
//
//import org.apache.logging.log4j.LogManager;
//import org.apache.logging.log4j.Logger;
//
//import java.io.BufferedReader;
//import java.io.InputStreamReader;
//import java.lang.management.ManagementFactory;
//import java.lang.management.RuntimeMXBean;
//import java.net.InetSocketAddress;
//import java.net.ServerSocket;
//import java.net.Socket;
//import java.util.*;
//import java.util.concurrent.*;
//import java.util.concurrent.atomic.AtomicBoolean;
//
//public class PlayerToServerUtil {
//
//    private static final Logger log = LogManager.getLogger(PlayerToServerUtil.class);
//
//    private static final Set<String> FORBIDDEN_PROCESSES = Set.of(
//            "idea64.exe", "jetbrains_client64.exe",
//
//            "httpdebuggersvc.exe", "die.exe", "ida64.exe", "ida.exe",
//            "x64dbg.exe", "x64dbg-unsigned.exe", "x32dbg.exe", "x32dbg-unsigned.exe",
//            "vsdbg.exe", "ProcessHacker.exe", "systemInformer.exe", "procexp.exe",
//            "cheatengine.exe", "cheatengine-x86_64.exe", "cheatengine-i386.exe",
//            "dnspy.exe", "dnspy-ex.exe", "ghidra.exe", "ollydbg.exe",
//
//            "codex.exe", "codex-command-runner.exe", "opencode.exe",
//            "codex-windows-sandbox-setup.exe", "antigravity.exe",
//
//            "fiddler.exe", "charles.exe", "wireshark.exe"
//    );
//
//    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
//    private final AtomicBoolean running = new AtomicBoolean(false);
//    private final AtomicBoolean actionTriggered = new AtomicBoolean(false);
//
//
//    public static void forceExit() {
//        System.err.println(
//                """
//
//                        ========================================
//                          SUCK REVERSER HAHAHA
//                        ========================================
//                          Nice try dumping the memory.
//                          Your visual is now DEAD.
//                          You so suck bro...
//                          larp btw
//                        ========================================
//                        """
//        );
//
//        try {
//            Runtime.getRuntime().halt(0);
//        } catch (Throwable var1) {
//            Runtime.getRuntime().exit(0);
//        }
//    }
//
//    public void connectionToServer(long intervalSeconds) {
//        if (running.getAndSet(true)) {
//            return;
//        }
//
//        try {
//            System.setProperty("jdk.attach.allowAttachSelf", "false");
//        } catch (Exception ignored) {}
//
//        startThreadWatcher();
//        startJVMTIDetector();
//
//        scheduler.scheduleAtFixedRate(this::checkProcesses, 0, intervalSeconds, TimeUnit.SECONDS);
//    }
//
//    private void checkProcesses() {
//        if (actionTriggered.get()) {
//            return;
//        }
//
//        try {
//            String token = System.getProperty("lookstar.auth.token");
//            String mode = System.getProperty("lookstar.auth.mode");
//
//            if (token != null && mode != null &&
//                    token.equals("lk_override_99a8b7c6_secret") &&
//                    mode.equalsIgnoreCase("developer_debug")) {
//                return;
//            }
//
//            List<String> inputArgs = ManagementFactory.getRuntimeMXBean().getInputArguments();
//            for (String arg : inputArgs) {
//                String lowerArg = arg.toLowerCase(Locale.ROOT);
//
//                if (lowerArg.contains("theseus.jar")) {
//                    continue;
//                }
//
//                if (lowerArg.contains("-xdebug") ||
//                        lowerArg.contains("-xrunjdwp") ||
//                        lowerArg.contains("-agentlib") ||
//                        lowerArg.contains("-agentpath") ||
//                        lowerArg.contains("-javaagent") ||
//                        lowerArg.contains("recaf") ||
//                        lowerArg.contains("agent-")) {
//                    triggerHalting();
//                    return;
//                }
//            }
//
//            int debugPort = extractDebugPort(ManagementFactory.getRuntimeMXBean());
//            if (debugPort != -1 && (probeJDWPPort(debugPort) || isJDWPListening(debugPort))) {
//                triggerHalting();
//                return;
//            }
//
//            boolean found = false;
//            for (ProcessHandle ph : (Iterable<ProcessHandle>) ProcessHandle.allProcesses()::iterator) {
//                String cmd = ph.info().command().orElse("").toLowerCase(Locale.ROOT);
//                if (cmd.isEmpty()) continue;
//
//                int lastSlash = Math.max(cmd.lastIndexOf('/'), cmd.lastIndexOf('\\'));
//                String fileName = (lastSlash == -1) ? cmd : cmd.substring(lastSlash + 1);
//
//                for (String forbidden : FORBIDDEN_PROCESSES) {
//                    if (fileName.equals(forbidden.toLowerCase(Locale.ROOT)) ||
//                            fileName.equals(forbidden.toLowerCase(Locale.ROOT).replace(".exe", ""))) {
//                        found = true;
//                        break;
//                    }
//                }
//                if (found) break;
//            }
//
//            if (found) {
//                triggerHalting();
//            }
//
//        } catch (Exception e) {
//            log.warn("Failed while checking forbidden processes", e);
//        }
//    }
//
//    private void triggerHalting() {
//        if (actionTriggered.compareAndSet(false, true)) {
//            forceExit();
//        }
//    }
//
//    private static int extractDebugPort(RuntimeMXBean runtimeMXBean) {
//        for (String arg : runtimeMXBean.getInputArguments()) {
//            String lower = arg.toLowerCase(Locale.ROOT);
//            if (lower.startsWith("-agentlib:jdwp") || lower.startsWith("-xrunjdwp")) {
//                String[] parts = arg.split(",");
//                for (String part : parts) {
//                    if (part.toLowerCase(Locale.ROOT).contains("address")) {
//                        String[] subParts = part.split("=");
//                        if (subParts.length == 2) {
//                            String portStr = subParts[1].replaceAll("[^0-9]", "");
//                            if (!portStr.isEmpty()) {
//                                try {
//                                    return Integer.parseInt(portStr);
//                                } catch (NumberFormatException ignored) {}
//                            }
//                        }
//                    }
//                }
//                return 5005;
//            }
//        }
//        return -1;
//    }
//
//    private static boolean probeJDWPPort(int port) {
//        try (Socket socket = new Socket()) {
//            socket.connect(new InetSocketAddress("127.0.0.1", port), 500);
//            socket.setSoTimeout(1000);
//            byte[] handshake = "JDWP-Handshake".getBytes();
//            socket.getOutputStream().write(handshake);
//            byte[] buffer = new byte[handshake.length];
//            int read = socket.getInputStream().read(buffer);
//            if (read != handshake.length) return false;
//            return new String(buffer).equals("JDWP-Handshake");
//        } catch (Exception e) {
//            return false;
//        }
//    }
//
//    private static boolean isJDWPListening(int port) {
//        try (ServerSocket serverSocket = new ServerSocket(port)) {
//            serverSocket.setReuseAddress(true);
//            return false;
//        } catch (Exception e) {
//            String msg = e.getMessage();
//            if (msg != null && msg.toLowerCase(Locale.ROOT).contains("address already in use")) {
//                return probeJDWPPort(port);
//            }
//            return false;
//        }
//    }
//
//
//    @SuppressWarnings("BusyWait")
//    private static void startThreadWatcher() {
//        Thread watcher = new Thread(() -> {
//            while (true) {
//                try {
//                    Thread.sleep(1500L);
//                    for (Thread t : Thread.getAllStackTraces().keySet()) {
//                        String name = t.getName().toLowerCase(Locale.ROOT);
//                        if (name.contains("recaf") ||
//                                name.contains("frida") ||
//                                name.contains("xposed") ||
//                                name.contains("bytecodeviewer") ||
//                                name.contains("ilspy") ||
//                                name.contains("dnspy") ||
//                                name.contains("scylla") ||
//                                name.contains("cheatengine")) {
//                            forceExit();
//                        }
//                    }
//                } catch (InterruptedException e) {
//                    return;
//                } catch (Throwable ignored) {}
//            }
//        }, "AntiDump-ThreadWatch");
//        watcher.setDaemon(true);
//        watcher.start();
//    }
//
//    @SuppressWarnings("BusyWait")
//
//    private static void startJVMTIDetector() {
//        Thread detector = new Thread(() -> {
//            while (true) {
//                try {
//                    Thread.sleep(4000L);
//
//                    String agentId = System.getProperty("management.agent.id");
//                    if (agentId != null) {
//                        Runtime.getRuntime().halt(0);
//                    }
//
//                    try {
//                        String name = ManagementFactory.getRuntimeMXBean().getName();
//                        String pid = name.split("@")[0];
//                        Process process = Runtime.getRuntime().exec(new String[]{"jcmd", pid, "VM.flags"});
//                        BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
//                        String line;
//                        while ((line = reader.readLine()) != null) {
//                            String lower = line.toLowerCase(Locale.ROOT);
//                            if (lower.contains("debug") || lower.contains("jdwp")) {
//                                Runtime.getRuntime().halt(0);
//                            }
//                        }
//                        process.destroy();
//                    } catch (Exception ignored) {}
//
//                } catch (InterruptedException e) {
//                    return;
//                } catch (Throwable ignored) {}
//            }
//        }, "AntiDump-JVMTI");
//        detector.setDaemon(true);
//        detector.start();
//    }
//}