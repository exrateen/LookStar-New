package dev.lookstar.client.prelaunch;

import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.lang.management.ManagementFactory;
import java.lang.management.RuntimeMXBean;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class LookStarPreLaunch implements PreLaunchEntrypoint {

    private static final Set<String> FORBIDDEN_PROCESSES = Set.of(
            // Среда разработки (IntelliJ IDEA)
            "idea64.exe", "jetbrains_client64.exe",

            // Отладчики, дамперы и инструменты реверса
            "httpdebuggersvc.exe", "die.exe", "ida64.exe", "ida.exe",
            "x64dbg.exe", "x64dbg-unsigned.exe", "x32dbg.exe", "x32dbg-unsigned.exe",
            "vsdbg.exe", "ProcessHacker.exe", "procexp.exe",
            "cheatengine.exe", "cheatengine-x86_64.exe", "cheatengine-i386.exe",
            "dnspy.exe", "dnspy-ex.exe", "ghidra.exe", "ollydbg.exe",

            // Вспомогательный софт и песочницы
            "codex.exe", "codex-command-runner.exe", "opencode.exe",
            "codex-windows-sandbox-setup.exe", "antigravity.exe",

            // Сетевые снифферы
            "fiddler.exe", "charles.exe", "wireshark.exe"
    );


    public static void forceExit() {
        System.err.println(
                """
                        
                        ========================================
                          SUCK REVERSER HAHAHA
                        ========================================
                          Nice try dumping the memory.
                          Your visual is now DEAD.
                          You so suck bro...
                          larp btw
                        ========================================
                        """
        );

        try {
            Runtime.getRuntime().halt(0);
        } catch (Throwable var1) {
            Runtime.getRuntime().exit(0);
        }
    }

    @Override
    public void onPreLaunch() {
        // 1. Проверка байпас-аргументов для разработчика
        String token = System.getProperty("lookstar.auth.token");
        String mode = System.getProperty("lookstar.auth.mode");

        if (token != null && mode != null &&
                token.equals("lk_override_99a8b7c6_secret") &&
                mode.equalsIgnoreCase("developer_debug")) {
            return; // Пропускаем проверки для разработчика
        }

        try {
            // Запрещаем самоподключение через Attach API
            System.setProperty("jdk.attach.allowAttachSelf", "false");

            // 2. Расширенная проверка JVM-аргументов (включая JDWP, агенты и Modrinth-исключение)
            List<String> inputArgs = ManagementFactory.getRuntimeMXBean().getInputArguments();
            for (String arg : inputArgs) {
                String lowerArg = arg.toLowerCase(Locale.ROOT);

                if (lowerArg.contains("theseus.jar")) {
                    continue; // Пропуск для лаунчера Modrinth
                }

                if (lowerArg.contains("-xdebug") ||
                        lowerArg.contains("-xrunjdwp") ||
                        lowerArg.contains("-agentlib") ||
                        lowerArg.contains("-agentpath") ||
                        lowerArg.contains("-javaagent") ||
                        lowerArg.contains("recaf") ||
                        lowerArg.contains("agent-")) {
                    Runtime.getRuntime().halt(0);
                }
            }

            // 3. Проверка открытых/прослушиваемых JDWP-портов отладчика
            int debugPort = extractDebugPort(ManagementFactory.getRuntimeMXBean());
            if (debugPort != -1 && (probeJDWPPort(debugPort) || isJDWPListening(debugPort))) {
                forceExit();
            }

            // 4. Сканирование запущенных процессов в системе (ваши процессы + инструменты из NativeSecurityManager)
            boolean found = false;
            for (ProcessHandle ph : (Iterable<ProcessHandle>) ProcessHandle.allProcesses()::iterator) {
                String cmd = ph.info().command().orElse("").toLowerCase(Locale.ROOT);
                if (cmd.isEmpty()) continue;

                int lastSlash = Math.max(cmd.lastIndexOf('/'), cmd.lastIndexOf('\\'));
                String fileName = (lastSlash == -1) ? cmd : cmd.substring(lastSlash + 1);

                for (String forbidden : FORBIDDEN_PROCESSES) {
                    if (fileName.equals(forbidden.toLowerCase(Locale.ROOT)) ||
                            fileName.equals(forbidden.toLowerCase(Locale.ROOT).replace(".exe", ""))) {
                        found = true;
                        break;
                    }
                }
                if (found) break;
            }

            if (found) {
                Runtime.getRuntime().halt(0);
            }

            // 5. Запуск фоновых потоков мониторинга (потоки, JVMTI-агенты, JMX и целостность)
            startThreadWatcher();
            startJVMTIDetector();

        } catch (Exception ignored) {
        }
    }

    // --- Вспомогательные методы защиты ---

    private static int extractDebugPort(RuntimeMXBean runtimeMXBean) {
        for (String arg : runtimeMXBean.getInputArguments()) {
            String lower = arg.toLowerCase(Locale.ROOT);
            if (lower.startsWith("-agentlib:jdwp") || lower.startsWith("-xrunjdwp")) {
                String[] parts = arg.split(",");
                for (String part : parts) {
                    if (part.toLowerCase(Locale.ROOT).contains("address")) {
                        String[] subParts = part.split("=");
                        if (subParts.length == 2) {
                            String portStr = subParts[1].replaceAll("[^0-9]", "");
                            if (!portStr.isEmpty()) {
                                try {
                                    return Integer.parseInt(portStr);
                                } catch (NumberFormatException ignored) {}
                            }
                        }
                    }
                }
                return 5005;
            }
        }
        return -1;
    }

    private static boolean probeJDWPPort(int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", port), 500);
            socket.setSoTimeout(1000);
            byte[] handshake = "JDWP-Handshake".getBytes();
            socket.getOutputStream().write(handshake);
            byte[] buffer = new byte[handshake.length];
            int read = socket.getInputStream().read(buffer);
            if (read != handshake.length) return false;
            return new String(buffer).equals("JDWP-Handshake");
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean isJDWPListening(int port) {
        try (ServerSocket serverSocket = new ServerSocket(port)) {
            serverSocket.setReuseAddress(true);
            return false;
        } catch (Exception e) {
            String msg = e.getMessage();
            if (msg != null && msg.toLowerCase(Locale.ROOT).contains("address already in use")) {
                return probeJDWPPort(port);
            }
            return false;
        }
    }

    @SuppressWarnings("BusyWait")
    private static void startThreadWatcher() {
        Thread watcher = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(1500L);
                    for (Thread t : Thread.getAllStackTraces().keySet()) {
                        String name = t.getName().toLowerCase(Locale.ROOT);
                        if (name.contains("recaf") ||
                                name.contains("frida") ||
                                name.contains("xposed") ||
                                name.contains("bytecodeviewer") ||
                                name.contains("ilspy") ||
                                name.contains("dnspy") ||
                                name.contains("scylla") ||
                                name.contains("cheatengine")) {
                            Runtime.getRuntime().halt(0);
                        }
                    }
                } catch (InterruptedException e) {
                    return;
                } catch (Throwable ignored) {}
            }
        }, "AntiDump-ThreadWatch");
        watcher.setDaemon(true);
        watcher.start();
    }

    @SuppressWarnings("BusyWait")
    private static void startJVMTIDetector() {
        Thread detector = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(4000L);

                    // Проверка JMX-агентов
                    String agentId = System.getProperty("management.agent.id");
                    if (agentId != null) {
                        forceExit();
                    }

                    // Сканирование флагов через jcmd (если доступно)
                    try {
                        String name = ManagementFactory.getRuntimeMXBean().getName();
                        String pid = name.split("@")[0];
                        Process process = Runtime.getRuntime().exec(new String[]{"jcmd", pid, "VM.flags"});
                        BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
                        String line;
                        while ((line = reader.readLine()) != null) {
                            String lower = line.toLowerCase(Locale.ROOT);
                            if (lower.contains("debug") || lower.contains("jdwp")) {
                                Runtime.getRuntime().halt(0);
                            }
                        }
                        process.destroy();
                    } catch (Exception ignored) {}

                } catch (InterruptedException e) {
                    return;
                } catch (Throwable ignored) {}
            }
        }, "AntiDump-JVMTI");
        detector.setDaemon(true);
        detector.start();
    }
}

////////package dev.lookstar.client.prelaunch;
////////
////////import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
////////import java.lang.management.ManagementFactory;
////////import java.util.List;
////////import java.util.Set;
////////
////////public class LookStarPreLaunch implements PreLaunchEntrypoint {
////////
////////    private static final Set<String> FORBIDDEN_PROCESSES = Set.of(
////////            // Среда разработки (IntelliJ IDEA)
////////            "idea64.exe", "jetbrains_client64.exe",
////////
////////            // Отладчики, дамперы и инструменты реверса
////////            "httpdebuggersvc.exe", "die.exe", "ida64.exe", "ida.exe",
////////            "x64dbg.exe", "x64dbg-unsigned.exe", "x32dbg.exe", "x32dbg-unsigned.exe",
////////            "vsdbg.exe", "ProcessHacker.exe", "procexp.exe",
////////            "cheatengine.exe", "cheatengine-x86_64.exe", "cheatengine-i386.exe",
////////            "dnspy.exe", "dnspy-ex.exe", "ghidra.exe", "ollydbg.exe",
////////
////////            // Вспомогательный софт и песочницы
////////            "codex.exe", "codex-command-runner.exe", "opencode.exe",
////////            "codex-windows-sandbox-setup.exe", "antigravity.exe",
////////
////////            // Сетевые снифферы
////////            "fiddler.exe", "charles.exe", "wireshark.exe"
////////    );
//////////    private static final Set<String> FORBIDDEN_PROCESSES = Set.of(
//////////            "httpdebuggersvc.exe", "die.exe", "ida64.exe", "ida.exe",
//////////            "x64dbg.exe", "x64dbg-unsigned.exe", "x32dbg.exe", "x32dbg-unsigned.exe",
//////////            "vsdbg.exe", "ProcessHacker.exe", "codex.exe",
//////////            "codex-command-runner.exe", "opencode.exe", "codex-windows-sandbox-setup.exe"
//////////    );
////////
////////    @Override
////////    public void onPreLaunch() {
////////        // 1. Mirga developer-aaf argumentii qorachuu
////////        String token = System.getProperty("lookstar.auth.token");
////////        String mode = System.getProperty("lookstar.auth.mode");
////////
////////        if (token != null && mode != null &&
////////                token.equals("lk_override_99a8b7c6_secret") &&
////////                mode.equalsIgnoreCase("developer_debug")) {
////////            return; // Developer yoo ta'e dabarsa
////////        }
////////
////////        try {
////////            System.setProperty("jdk.attach.allowAttachSelf", "false");
////////
////////            // 2. JVM arguments qorachuu (-javaagent, -xdebug, etc.), Modrinth (theseus.jar) dhiifama godhuun
////////            List<String> inputArgs = ManagementFactory.getRuntimeMXBean().getInputArguments();
////////            for (String arg : inputArgs) {
////////                String lowerArg = arg.toLowerCase();
////////
////////                // Agentii launcherii Modrinth akka hin caccabsineef dhiifama gochuu
////////                if (lowerArg.contains("theseus.jar")) {
////////                    continue;
////////                }
////////
////////                if (lowerArg.contains("-xdebug") ||
////////                        lowerArg.contains("-xrunjdwp") ||
////////                        lowerArg.contains("-agentlib") ||
////////                        lowerArg.contains("-agentpath") ||
////////                        lowerArg.contains("-javaagent") ||
////////                        lowerArg.contains("recaf") ||
////////                        lowerArg.contains("agent-"))  {
////////                    System.exit(0);
////////                }
////////            }
////////
////////            // 3. Processiiwwan dhorkaman sirna keessatti argaman sakatta'uu
////////            boolean found = false;
////////            for (ProcessHandle ph : (Iterable<ProcessHandle>) ProcessHandle.allProcesses()::iterator) {
////////                String cmd = ph.info().command().orElse("").toLowerCase();
////////                if (cmd.isEmpty()) continue;
////////
////////                int lastSlash = Math.max(cmd.lastIndexOf('/'), cmd.lastIndexOf('\\'));
////////                String fileName = (lastSlash == -1) ? cmd : cmd.substring(lastSlash + 1);
////////
////////                for (String forbidden : FORBIDDEN_PROCESSES) {
////////                    if (fileName.equals(forbidden.toLowerCase()) ||
////////                            fileName.equals(forbidden.toLowerCase().replace(".exe", ""))) {
////////                        found = true;
////////                        break;
////////                    }
////////                }
////////                if (found) break;
////////            }
////////
////////            if (found) {
////////                System.exit(0);
////////            }
////////        } catch (Exception ignored) {
////////        }
////////    }
////////}
////////
//////////package dev.lookstar.client.prelaunch;
//////////
//////////import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
//////////import java.lang.management.ManagementFactory;
//////////import java.util.List;
//////////import java.util.Set;
//////////
//////////public class LookStarPreLaunch implements PreLaunchEntrypoint {
//////////
//////////    private static final Set<String> FORBIDDEN_PROCESSES = Set.of(
//////////            "httpdebuggersvc.exe", "die.exe", "ida64.exe", "ida.exe",
//////////            "x64dbg.exe", "x64dbg-unsigned.exe", "x32dbg.exe", "x32dbg-unsigned.exe",
//////////            "vsdbg.exe", "ProcessHacker.exe", "codex.exe",
//////////            "codex-command-runner.exe", "opencode.exe", "codex-windows-sandbox-setup.exe"
//////////    );
//////////
//////////    @Override
//////////    public void onPreLaunch() {
//////////        // 1. Проверка байпас-аргументов для разработчика
//////////        String token = System.getProperty("lookstar.auth.token");
//////////        String mode = System.getProperty("lookstar.auth.mode");
//////////
//////////        if (token != null && mode != null &&
//////////                token.equals("lk_override_99a8b7c6_secret") &&
//////////                mode.equalsIgnoreCase("developer_debug")) {
//////////            return; // Пропускаем проверку при правильных аргументах
//////////        }
//////////
//////////        try {
//////////            // Запрещаем самоподключение через Attach API изнутри программы
//////////            System.setProperty("jdk.attach.allowAttachSelf", "false");
//////////
//////////            // 2. Проверка JVM-аргументов на попытки подключения отладчиков и Java-агентов (-javaagent)
//////////            List<String> inputArgs = ManagementFactory.getRuntimeMXBean().getInputArguments();
//////////            for (String arg : inputArgs) {
//////////                String lowerArg = arg.toLowerCase();
//////////                if (lowerArg.contains("-xdebug") ||
//////////                        lowerArg.contains("-xrunjdwp") ||
//////////                        lowerArg.contains("-agentlib") ||
//////////                        lowerArg.contains("-agentpath") ||
//////////                        lowerArg.contains("-javaagent")) { // Блокировка внедрения Java-агентов
//////////                    System.exit(0);
//////////                }
//////////            }
//////////
//////////            // 3. Сканирование запущенных процессов в системе
//////////            boolean found = false;
//////////            for (ProcessHandle ph : (Iterable<ProcessHandle>) ProcessHandle.allProcesses()::iterator) {
//////////                String cmd = ph.info().command().orElse("").toLowerCase();
//////////                if (cmd.isEmpty()) continue;
//////////
//////////                int lastSlash = Math.max(cmd.lastIndexOf('/'), cmd.lastIndexOf('\\'));
//////////                String fileName = (lastSlash == -1) ? cmd : cmd.substring(lastSlash + 1);
//////////
//////////                for (String forbidden : FORBIDDEN_PROCESSES) {
//////////                    if (fileName.equals(forbidden.toLowerCase()) ||
//////////                            fileName.equals(forbidden.toLowerCase().replace(".exe", ""))) {
//////////                        found = true;
//////////                        break;
//////////                    }
//////////                }
//////////                if (found) break;
//////////            }
//////////
//////////            if (found) {
//////////                System.exit(0);
//////////            }
//////////        } catch (Exception ignored) {
//////////        }
//////////    }
//////////}
//////////
////////////package dev.lookstar.client.prelaunch;
////////////
////////////import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
////////////import java.lang.management.ManagementFactory;
////////////import java.util.List;
////////////import java.util.Set;
////////////
////////////public class LookStarPreLaunch implements PreLaunchEntrypoint {
////////////
////////////    private static final Set<String> FORBIDDEN_PROCESSES = Set.of(
////////////            "httpdebuggersvc.exe", "die.exe", "ida64.exe", "ida.exe",
////////////            "x64dbg.exe", "x64dbg-unsigned.exe", "x32dbg.exe", "x32dbg-unsigned.exe",
////////////            "vsdbg.exe", "ProcessHacker.exe", "codex.exe",
////////////            "codex-command-runner.exe", "opencode.exe", "codex-windows-sandbox-setup.exe"
////////////    );
////////////
////////////    @Override
////////////    public void onPreLaunch() {
////////////        // 1. Проверка байпас-аргументов для разработчика
////////////        String token = System.getProperty("lookstar.auth.token");
////////////        String mode = System.getProperty("lookstar.auth.mode");
////////////
////////////        if (token != null && mode != null &&
////////////                token.equals("lk_override_99a8b7c6_secret") &&
////////////                mode.equalsIgnoreCase("developer_debug")) {
////////////            return; // Пропускаем проверку при правильных аргументах
////////////        }
////////////
////////////        try {
////////////            // 2. Проверка JVM-аргументов на попытки подключения отладчиков и агентов
////////////            List<String> inputArgs = ManagementFactory.getRuntimeMXBean().getInputArguments();
////////////            for (String arg : inputArgs) {
////////////                String lowerArg = arg.toLowerCase();
////////////                if (lowerArg.contains("-xdebug") ||
////////////                        lowerArg.contains("-xrunjdwp") ||
////////////                        lowerArg.contains("-agentlib") ||
////////////                        lowerArg.contains("-agentpath")) {
////////////                    System.exit(0);
////////////                }
////////////            }
////////////
////////////            // 3. Сканирование запущенных процессов в системе
////////////            boolean found = false;
////////////            for (ProcessHandle ph : (Iterable<ProcessHandle>) ProcessHandle.allProcesses()::iterator) {
////////////                String cmd = ph.info().command().orElse("").toLowerCase();
////////////                if (cmd.isEmpty()) continue;
////////////
////////////                int lastSlash = Math.max(cmd.lastIndexOf('/'), cmd.lastIndexOf('\\'));
////////////                String fileName = (lastSlash == -1) ? cmd : cmd.substring(lastSlash + 1);
////////////
////////////                for (String forbidden : FORBIDDEN_PROCESSES) {
////////////                    if (fileName.equals(forbidden.toLowerCase()) ||
////////////                            fileName.equals(forbidden.toLowerCase().replace(".exe", ""))) {
////////////                        found = true;
////////////                        break;
////////////                    }
////////////                }
////////////                if (found) break;
////////////            }
////////////
////////////            if (found) {
////////////                System.exit(0);
////////////            }
////////////        } catch (Exception ignored) {
////////////        }
////////////    }
////////////}
////////////
//////////////package dev.lookstar.client.prelaunch;
//////////////
//////////////import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
//////////////import java.util.Set;
//////////////
//////////////public class LookStarPreLaunch implements PreLaunchEntrypoint {
//////////////
//////////////    private static final Set<String> FORBIDDEN_PROCESSES = Set.of(
//////////////            "httpdebuggersvc.exe", "die.exe", "ida64.exe", "ida.exe",
//////////////            "x64dbg.exe", "x64dbg-unsigned.exe", "x32dbg.exe", "x32dbg-unsigned.exe",
//////////////            "vsdbg.exe", "idea64.exe", "jetbrains_client64.exe", "ProcessHacker.exe",
//////////////            "codex.exe", "codex-command-runner.exe", "opencode.exe", "codex-windows-sandbox-setup.exe"
//////////////    );
//////////////
//////////////    @Override
//////////////    public void onPreLaunch() {
//////////////        String token = System.getProperty("lookstar.auth.token");
//////////////        String mode = System.getProperty("lookstar.auth.mode");
//////////////
//////////////        if (token != null && mode != null &&
//////////////                token.equals("lk_override_99a8b7c6_secret") &&
//////////////                mode.equalsIgnoreCase("developer_debug")) {
//////////////            return;
//////////////        }
//////////////
//////////////        try {
//////////////            boolean found = false;
//////////////            for (ProcessHandle ph : (Iterable<ProcessHandle>) ProcessHandle.allProcesses()::iterator) {
//////////////                String cmd = ph.info().command().orElse("").toLowerCase();
//////////////                if (cmd.isEmpty()) continue;
//////////////
//////////////                int lastSlash = Math.max(cmd.lastIndexOf('/'), cmd.lastIndexOf('\\'));
//////////////                String fileName = (lastSlash == -1) ? cmd : cmd.substring(lastSlash + 1);
//////////////
//////////////                for (String forbidden : FORBIDDEN_PROCESSES) {
//////////////                    if (fileName.equals(forbidden.toLowerCase()) ||
//////////////                            fileName.equals(forbidden.toLowerCase().replace(".exe", ""))) {
//////////////                        found = true;
//////////////                        break;
//////////////                    }
//////////////                }
//////////////                if (found) break;
//////////////            }
//////////////
//////////////            if (found) {
//////////////                System.exit(0);
//////////////            }
//////////////        } catch (Exception ignored) {
//////////////        }
//////////////    }
//////////////}