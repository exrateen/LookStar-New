package dev.lookstar.client.util.music;

import com.sun.jna.Function;
import com.sun.jna.Native;
import com.sun.jna.Pointer;
import com.sun.jna.platform.win32.Guid;
import com.sun.jna.platform.win32.Ole32;
import com.sun.jna.ptr.FloatByReference;
import com.sun.jna.ptr.PointerByReference;
import dev.lookstar.client.LookStarClient;

/**
 * Автор exrateen
 * Дата создания: 30.09.2026, в 17:45
 */
public final class AudioMeter {
    private static final Guid.CLSID CLSID_MM_DEVICE_ENUMERATOR = new Guid.CLSID("{BCDE0395-E52F-467C-8E3D-C4579291692E}");
    private static final Guid.IID IID_IMM_DEVICE_ENUMERATOR = new Guid.IID("{A95664D2-9614-4F35-A746-DE8DB63617E6}");
    private static final Guid.IID IID_AUDIO_METER_INFORMATION = new Guid.IID("{C02216F6-8C67-4B5B-9D00-D008E73E0064}");
    private static final int CLSCTX_ALL = 0x17;
    private static final int TICK_MS = 30;
    private static final float[] BAR_HZ = {1.7f, 2.4f, 2.0f, 2.8f};
    private static final float[] BAR_PHASE0 = {0.3f, 1.9f, 4.1f, 2.6f};

    private static volatile boolean started = false;
    private static volatile boolean available = false;
    private static volatile float bar0, bar1, bar2, bar3;

    private AudioMeter() {
    }

    public static float bar(int i) {
        if (!started) {
            start();
        }
        if (!available) {
            return -1.0f;
        }
        return switch (i & 3) {
            case 0 -> bar0;
            case 1 -> bar1;
            case 2 -> bar2;
            default -> bar3;
        };
    }

    private static synchronized void start() {
        if (started) {
            return;
        }
        started = true;
        Thread thread = new Thread(AudioMeter::run, "LookStar-AudioMeter");
        thread.setDaemon(true);
        thread.start();
    }

    @SuppressWarnings("BusyWait")
    private static void run() {
        try {
            Ole32.INSTANCE.CoInitializeEx(null, Ole32.COINIT_MULTITHREADED);
        } catch (Throwable e) {
            LookStarClient.LOGGER.warn("Аудио-метр: CoInitializeEx не удался: {}", e.toString());
            return;
        }
        Pointer meter = null;
        float rollingMax = 0.05f;
        float envelope = 0.0f;
        float[] phase = BAR_PHASE0.clone();
        long retryAt = 0L;
        FloatByReference peakRef = new FloatByReference();
        while (true) {
            try {
                Thread.sleep(TICK_MS);
            } catch (InterruptedException e) {
                return;
            }
            try {
                if (meter == null) {
                    long now = System.currentTimeMillis();
                    if (now < retryAt) {
                        continue;
                    }
                    meter = openMeter();
                    if (meter == null) {
                        available = false;
                        retryAt = now + 15000L;
                        continue;
                    }
                    available = true;
                }
                if (comCall(meter, 3, peakRef) != 0) {
                    comCall(meter, 2);
                    meter = null;
                    available = false;
                    retryAt = System.currentTimeMillis() + 1000L;
                    continue;
                }
                float peak = peakRef.getValue();
                rollingMax = Math.max(Math.max(peak, 0.02f), rollingMax * 0.9993f);
                float norm = Math.min(1.0f, peak / rollingMax);
                envelope += (norm - envelope) * (norm > envelope ? 0.5f : 0.1f);
                float energy = (float) Math.sqrt(envelope);
                float level = 0.18f + 0.82f * energy;
                float dt = TICK_MS / 1000.0f;
                float speedMul = 0.6f + 1.4f * energy;
                for (int i = 0; i < 4; ++i) {
                    phase[i] += dt * (float)(Math.PI * 2.0) * BAR_HZ[i] * speedMul;
                }
                bar0 = level * (0.45f + 0.55f * (0.5f + 0.5f * (float) Math.sin(phase[0])));
                bar1 = level * (0.45f + 0.55f * (0.5f + 0.5f * (float) Math.sin(phase[1])));
                bar2 = level * (0.45f + 0.55f * (0.5f + 0.5f * (float) Math.sin(phase[2])));
                bar3 = level * (0.45f + 0.55f * (0.5f + 0.5f * (float) Math.sin(phase[3])));
            } catch (Throwable e) {
                if (meter != null) {
                    try {
                        comCall(meter, 2);
                    } catch (Throwable ignored) {
                    }
                    meter = null;
                }
                available = false;
                retryAt = System.currentTimeMillis() + 15000L;
                LookStarClient.LOGGER.warn("Аудио-метр отвалился, повтор через 15с: {}", e.toString());
            }
        }
    }

    private static Pointer openMeter() {
        PointerByReference out = new PointerByReference();
        if (Ole32.INSTANCE.CoCreateInstance(CLSID_MM_DEVICE_ENUMERATOR, null,
                CLSCTX_ALL, IID_IMM_DEVICE_ENUMERATOR, out).intValue() != 0) {
            return null;
        }
        Pointer enumerator = out.getValue();
        try {
            PointerByReference deviceRef = new PointerByReference();
            if (comCall(enumerator, 4, 0, 1, deviceRef) != 0) {
                return null;
            }
            Pointer device = deviceRef.getValue();
            try {
                PointerByReference meterRef = new PointerByReference();
                if (comCall(device, 3, IID_AUDIO_METER_INFORMATION, CLSCTX_ALL,
                        Pointer.NULL, meterRef) != 0) {
                    return null;
                }
                return meterRef.getValue();
            } finally {
                comCall(device, 2);
            }
        } finally {
            comCall(enumerator, 2);
        }
    }

    private static int comCall(Pointer iface, int vtblIndex, Object... args) {
        Pointer vtbl = iface.getPointer(0);
        Function fn = Function.getFunction(vtbl.getPointer((long) vtblIndex * Native.POINTER_SIZE));
        Object[] full = new Object[args.length + 1];
        full[0] = iface;
        System.arraycopy(args, 0, full, 1, args.length);
        return fn.invokeInt(full);
    }
}