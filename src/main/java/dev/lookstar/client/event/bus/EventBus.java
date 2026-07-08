package dev.lookstar.client.event.bus;

import dev.lookstar.client.event.LookStarEvent;
import dev.lookstar.client.event.SubscribeEvent;
import org.jspecify.annotations.NonNull;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public final class EventBus {
    private static final MethodHandles.Lookup LOOKUP = MethodHandles.lookup();
    private static final MethodType NORMALIZED_HANDLER_TYPE = MethodType.methodType(void.class, LookStarEvent.class);
    private static final Handler[] EMPTY_HANDLERS = new Handler[0];
    private static final Comparator<Handler> DISPATCH_ORDER = Comparator
            .comparingInt(Handler::priority)
            .reversed()
            .thenComparingLong(Handler::order);
    private static final ClassValue<HandlerDescriptor[]> DESCRIPTORS = new ClassValue<>() {
        @Override
        protected HandlerDescriptor[] computeValue(@NonNull Class<?> type) {
            return scan(type);
        }
    };

    private final Object subscriptionLock = new Object();
    private final IdentityHashMap<Object, Handler[]> subscriptions = new IdentityHashMap<>();
    private final ConcurrentHashMap<Class<? extends LookStarEvent>, Handler[]> handlersByType = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Class<? extends LookStarEvent>, Handler[]> dispatchCache = new ConcurrentHashMap<>();
    private final AtomicLong order = new AtomicLong();

    private static Handler[] append(Handler[] current, Handler handler) {
        if (current == null || current.length == 0) {
            return new Handler[]{handler};
        }

        Handler[] next = Arrays.copyOf(current, current.length + 1);
        next[current.length] = handler;
        return next;
    }

    private static Handler[] remove(Handler[] current, Handler handler) {
        if (current.length == 1 && current[0] == handler) {
            return null;
        }

        Handler[] next = new Handler[current.length - 1];
        int index = 0;

        for (Handler currentHandler : current) {
            if (currentHandler != handler) {
                if (index == next.length) {
                    return current;
                }
                next[index++] = currentHandler;
            }
        }

        return index == next.length ? next : current;
    }

    private static HandlerDescriptor[] scan(Class<?> subscriberType) {
        List<HandlerDescriptor> descriptors = new ArrayList<>();

        for (Class<?> type = subscriberType; type != null && type != Object.class; type = type.getSuperclass()) {
            for (Method method : type.getDeclaredMethods()) {
                SubscribeEvent annotation = method.getAnnotation(SubscribeEvent.class);
                if (annotation == null) {
                    continue;
                }

                descriptors.add(createDescriptor(subscriberType, method, annotation));
            }
        }

        return descriptors.toArray(HandlerDescriptor[]::new);
    }

    private static HandlerDescriptor createDescriptor(Class<?> subscriberType, Method method, SubscribeEvent annotation) {
        if (Modifier.isStatic(method.getModifiers())) {
            throw invalidHandler(subscriberType, method, "must not be static");
        }

        if (method.getReturnType() != void.class) {
            throw invalidHandler(subscriberType, method, "must return void");
        }

        Class<?>[] parameters = method.getParameterTypes();
        if (parameters.length != 1) {
            throw invalidHandler(subscriberType, method, "must have exactly one event parameter");
        }

        if (!LookStarEvent.class.isAssignableFrom(parameters[0])) {
            throw invalidHandler(subscriberType, method, "parameter must extend LookStarEvent");
        }

        method.setAccessible(true);

        @SuppressWarnings("unchecked")
        Class<? extends LookStarEvent> eventType = (Class<? extends LookStarEvent>) parameters[0];
        return new HandlerDescriptor(method, eventType, annotation.priority());
    }

    private static IllegalStateException invalidHandler(Class<?> subscriberType, Method method, String reason) {
        return new IllegalStateException("Invalid event handler " + subscriberType.getName() + "#" + method.getName() + ": " + reason);
    }

    public void subscribe(Object subscriber) {
        Objects.requireNonNull(subscriber, "subscriber");

        HandlerDescriptor[] descriptors = DESCRIPTORS.get(subscriber.getClass());
        if (descriptors.length == 0) {
            return;
        }

        synchronized (subscriptionLock) {
            if (subscriptions.containsKey(subscriber)) {
                return;
            }

            Handler[] handlers = new Handler[descriptors.length];
            for (int i = 0; i < descriptors.length; i++) {
                handlers[i] = descriptors[i].bind(subscriber, order.getAndIncrement());
            }

            subscriptions.put(subscriber, handlers);

            for (Handler handler : handlers) {
                Class<? extends LookStarEvent> eventType = handler.eventType();
                handlersByType.put(eventType, append(handlersByType.get(eventType), handler));
            }

            dispatchCache.clear();
        }
    }

    public void unsubscribe(Object subscriber) {
        Objects.requireNonNull(subscriber, "subscriber");

        synchronized (subscriptionLock) {
            Handler[] handlers = subscriptions.remove(subscriber);
            if (handlers == null) {
                return;
            }

            for (Handler handler : handlers) {
                Class<? extends LookStarEvent> eventType = handler.eventType();
                Handler[] current = handlersByType.get(eventType);
                if (current != null) {
                    Handler[] next = remove(current, handler);
                    if (next == null) {
                        handlersByType.remove(eventType);
                    } else if (next != current) {
                        handlersByType.put(eventType, next);
                    }
                }
            }

            dispatchCache.clear();
        }
    }

    public <T extends LookStarEvent> T post(T event) {
        Objects.requireNonNull(event, "event");

        synchronized (subscriptionLock) {
            dispatch(event);
        }

        return event;
    }

    private void dispatch(LookStarEvent event) {
        Class<? extends LookStarEvent> eventType = event.getClass();
        Handler[] handlers = dispatchCache.computeIfAbsent(eventType, this::buildDispatchChain);

        for (Handler handler : handlers) {
            handler.invoke(event);
        }
    }

    public void clear() {
        synchronized (subscriptionLock) {
            subscriptions.clear();
            handlersByType.clear();
            dispatchCache.clear();
        }
    }

    private Handler[] buildDispatchChain(Class<? extends LookStarEvent> eventType) {
        List<Handler> handlers = new ArrayList<>();

        handlersByType.forEach((registeredType, registeredHandlers) -> {
            if (registeredType.isAssignableFrom(eventType)) {
                handlers.addAll(Arrays.asList(registeredHandlers));
            }
        });

        if (handlers.isEmpty()) {
            return EMPTY_HANDLERS;
        }

        handlers.sort(DISPATCH_ORDER);
        return handlers.toArray(Handler[]::new);
    }

    private record HandlerDescriptor(Method method, Class<? extends LookStarEvent> eventType, int priority) {
        private Handler bind(Object subscriber, long order) {
            try {
                MethodHandles.Lookup privateLookup = MethodHandles.privateLookupIn(method.getDeclaringClass(), LOOKUP);
                MethodHandle handle = privateLookup
                        .unreflect(method)
                        .bindTo(subscriber)
                        .asType(NORMALIZED_HANDLER_TYPE);

                return new Handler(eventType, priority, order, handle, method);
            } catch (IllegalAccessException e) {
                throw new IllegalStateException("Cannot bind event handler " + method, e);
            }
        }
    }

    private record Handler(Class<? extends LookStarEvent> eventType, int priority, long order, MethodHandle handle,
                           Method method) {
        private void invoke(LookStarEvent event) {
            try {
                handle.invokeExact(event);
            } catch (Throwable throwable) {
                throw new EventDispatchException(method, event, throwable);
            }
        }
    }

    public static final class EventDispatchException extends RuntimeException {
        private EventDispatchException(Method method, LookStarEvent event, Throwable cause) {
            super("LookStarEvent handler " + method + " failed while dispatching " + event.getClass().getName(), cause);
        }
    }

}
