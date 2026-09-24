package cz.ok1job.cvut.dsva.worker;

import java.util.EnumMap;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

import cz.ok1job.cvut.dsva.utils.*;
import cz.ok1job.cvut.dsva.utils.network.*;
import cz.ok1job.cvut.dsva.worker.Specific.*;
import cz.ok1job.cvut.dsva.utils.enums.Type;


public class Worker implements INetwork {
    private final EnumMap<Type, Node> instances = new EnumMap<>(Type.class);
    private Node instance;
    private WorkerId id;

    public Worker(Type type) {
        this.id = WorkerId.generate();
        for (Type t : Type.values()) {
            instances.put(t, createInstance(t));
        }
        this.instance = instances.get(type);
    }

    public <T extends Node> T get(Class<T> type) {
        return type.cast(instance);
    }

    @SuppressWarnings("unchecked")
    public <T extends NodeBehavior> T get(Type type) {
        return switch (type) {
            case NODE -> (T) instances.get(Type.NODE).getBehavior();
            case CONTROL -> (T) instances.get(Type.CONTROL).getBehavior();
            case SLAVE -> (T) instances.get(Type.SLAVE).getBehavior();
            case MASTER -> (T) instances.get(Type.MASTER).getBehavior();
        };
    }

    public Object invoke(String methodName, Object... arguments) {
        Object behavior = instance.getBehavior();
        Method method = findMethod(behavior.getClass(), methodName, arguments);
        try {
            return method.invoke(behavior, arguments);
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException("Cannot access behavior method " + methodName, exception);
        } catch (InvocationTargetException exception) {
            Throwable cause = exception.getCause();
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new IllegalStateException("Behavior method failed: " + methodName, cause);
        }
    }

    private Method findMethod(Class<?> behaviorType, String methodName, Object[] arguments) {
        for (Method method : behaviorType.getMethods()) {
            Class<?>[] parameterTypes = method.getParameterTypes();
            if (!method.getName().equals(methodName) || parameterTypes.length != arguments.length) {
                continue;
            }

            boolean matches = true;
            for (int index = 0; index < parameterTypes.length; index++) {
                if (arguments[index] == null || !parameterTypes[index].isInstance(arguments[index])) {
                    matches = false;
                    break;
                }
            }
            if (matches) {
                return method;
            }
        }
        throw new IllegalArgumentException("Behavior " + behaviorType.getSimpleName()
                + " has no method " + methodName + " with the supplied arguments");
    }

    public Type getType() {
        return instance.getType();
    }

    private Node createInstance(Type type) {
        return switch (type) {
            case NODE -> new Node(this, type);
            case CONTROL -> new Control(this, type);
            case MASTER -> new Master(this, type);
            case SLAVE -> new Slave(this, type);
        };
    }

    public Node getInstance() {
        return instance;
    }

    public void transformRole(Type newType) {
        instance = instances.get(newType);
    }

    public WorkerId id() {
        return id;
    }

    public void changeId(WorkerId id) {
        this.id = id;
    }

    public static class Node {
        private final Type type;
        private final NodeBehavior behavior;

        protected Node(Worker worker, Type type) {
            this.type = type;
            this.behavior = new NodeBehavior(worker);
        }

        public final Type getType() {
            return type;
        }

        public WorkerId getId() {
            return behavior.getId();
        }

        public NodeBehavior getBehavior() {
            return behavior;
        }

        public void changeType(Type newType) {
            behavior.changeType(newType);
        }
    }

    public static class Control extends Node {
        private final ControlBehavior behavior;

        protected Control(Worker worker, Type type) {
            super(worker, type);
            this.behavior = new ControlBehavior(worker);
        }

        public void changeId(WorkerId id) {
            behavior.changeId(id);
        }

        @Override
        public ControlBehavior getBehavior() {
            return behavior;
        }
    }

    public static class Slave extends Control {
        @SuppressWarnings("unused")
        private final SlaveBehavior behavior;

        protected Slave(Worker worker, Type type) {
            super(worker, type);
            this.behavior = new SlaveBehavior(worker);
        }

        @Override
        public SlaveBehavior getBehavior() {
            return behavior;
        }
    }

    public static class Master extends Slave {
        @SuppressWarnings("unused")
        private final MasterBehavior behavior;

        protected Master(Worker worker, Type type) {
            super(worker, type);
            this.behavior = new MasterBehavior(worker);
        }

        @Override
        public MasterBehavior getBehavior() {
            return behavior;
        }
    }
}
