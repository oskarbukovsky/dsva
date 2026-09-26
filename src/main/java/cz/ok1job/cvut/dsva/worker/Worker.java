package cz.ok1job.cvut.dsva.worker;

import java.util.EnumMap;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import lombok.Getter;

import cz.ok1job.cvut.dsva.utils.*;
import cz.ok1job.cvut.dsva.utils.network.*;
import cz.ok1job.cvut.dsva.worker.Specific.*;
import cz.ok1job.cvut.dsva.utils.enums.WorkerType;
import cz.ok1job.cvut.dsva.utils.enums.WorkerActions;

public class Worker implements INetwork {
    private final EnumMap<WorkerType, Node> instances = new EnumMap<>(WorkerType.class);
    private Node instance;
    @Getter
    private WorkerId id;

    public Worker(WorkerType type) {
        this.id = WorkerId.generate();
        for (WorkerType t : WorkerType.values()) {
            instances.put(t, createInstance(t));
        }
        this.instance = instances.get(type);
    }

    public <T extends Node> T get(Class<T> type) {
        return type.cast(instance);
    }

    @SuppressWarnings("unchecked")
    public <T extends NodeBehavior> T get(WorkerType type) {
        return switch (type) {
            case NODE -> (T) instances.get(WorkerType.NODE).getBehavior();
            case CONTROL -> (T) instances.get(WorkerType.CONTROL).getBehavior();
            case SLAVE -> (T) instances.get(WorkerType.SLAVE).getBehavior();
            case MASTER -> (T) instances.get(WorkerType.MASTER).getBehavior();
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

    public Object invoke(WorkerActions.Action action, Object... arguments) {
        return invoke(action.methodName(), arguments);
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

    public WorkerType getType() {
        return instance.getType();
    }

    private Node createInstance(WorkerType type) {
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

    public void transformRole(WorkerType newType) {
        instance = instances.get(newType);
    }

    public WorkerId id() {
        return id;
    }

    public void changeId(WorkerId id) {
        this.id = id;
    }

    public static class Node {
        private final WorkerType type;
        private final NodeBehavior behavior;

        protected Node(Worker worker, WorkerType type) {
            this.type = type;
            this.behavior = new NodeBehavior(worker);
        }

        public final WorkerType getType() {
            return type;
        }

        public WorkerId getId() {
            return behavior.getId();
        }

        public NodeBehavior getBehavior() {
            return behavior;
        }

        public void changeType(WorkerType newType) {
            behavior.changeType(newType);
        }
    }

    public static class Control extends Node {
        private final ControlBehavior behavior;

        protected Control(Worker worker, WorkerType type) {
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
        // @SuppressWarnings("unused")
        private final SlaveBehavior behavior;

        protected Slave(Worker worker, WorkerType type) {
            super(worker, type);
            this.behavior = new SlaveBehavior(worker);
        }

        @Override
        public SlaveBehavior getBehavior() {
            return behavior;
        }
    }

    public static class Master extends Slave {
        // @SuppressWarnings("unused")
        private final MasterBehavior behavior;

        protected Master(Worker worker, WorkerType type) {
            super(worker, type);
            this.behavior = new MasterBehavior(worker);
        }

        @Override
        public MasterBehavior getBehavior() {
            return behavior;
        }
    }
}
