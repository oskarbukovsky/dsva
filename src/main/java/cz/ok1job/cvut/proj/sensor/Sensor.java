package cz.ok1job.cvut.proj.sensor;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.EnumMap;

import cz.ok1job.cvut.proj.sensor.Specific.ControlBehavior;
import cz.ok1job.cvut.proj.sensor.Specific.MasterBehavior;
import cz.ok1job.cvut.proj.sensor.Specific.NodeBehavior;
import cz.ok1job.cvut.proj.sensor.Specific.SlaveBehavior;
import cz.ok1job.cvut.proj.utils.SensorId;
import cz.ok1job.cvut.proj.utils.enums.SensorActions;
import cz.ok1job.cvut.proj.utils.enums.SensorType;
import cz.ok1job.cvut.proj.utils.network.INetwork;

public class Sensor implements INetwork {
    private final EnumMap<SensorType, Node> instances = new EnumMap<>(SensorType.class);
    private final SensorType initialType;
    private Node instance;
    private SensorId id;

    public Sensor(SensorType type) {
        this.id = SensorId.generate();
        this.initialType = type;
    }

    public <T extends Node> T get(Class<T> type) {
        ensureInstances();
        return type.cast(instance);
    }

    @SuppressWarnings("unchecked")
    public <T extends NodeBehavior> T get(SensorType type) {
        ensureInstances();
        return switch (type) {
            case NODE -> (T) instances.get(SensorType.NODE).getBehavior();
            case CONTROL -> (T) instances.get(SensorType.CONTROL).getBehavior();
            case SLAVE -> (T) instances.get(SensorType.SLAVE).getBehavior();
            case MASTER -> (T) instances.get(SensorType.MASTER).getBehavior();
        };
    }

    public Object invoke(String methodName, Object... arguments) {
        ensureInstances();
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

    public Object invoke(SensorActions.Action action, Object... arguments) {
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

    public SensorType getType() {
        ensureInstances();
        return instance.getType();
    }

    private void ensureInstances() {
        if (instance != null) {
            return;
        }
        for (SensorType t : SensorType.values()) {
            instances.put(t, createInstance(t));
        }
        instance = instances.get(initialType);
    }

    private Node createInstance(SensorType type) {
        return switch (type) {
            case NODE -> new Node(this, type);
            case CONTROL -> new Control(this, type);
            case MASTER -> new Master(this, type);
            case SLAVE -> new Slave(this, type);
        };
    }

    public Node getInstance() {
        ensureInstances();
        return instance;
    }

    public void transformRole(SensorType newType) {
        ensureInstances();
        instance = instances.get(newType);
    }

    public SensorId id() {
        return id;
    }

    public void changeId(SensorId id) {
        this.id = id;
    }

    public static class Node {
        private final SensorType type;
        private final NodeBehavior behavior;

        protected Node(Sensor sensor, SensorType type) {
            this.type = type;
            this.behavior = new NodeBehavior(sensor);
        }

        public final SensorType getType() {
            return type;
        }

        public SensorId getId() {
            return behavior.getId();
        }

        public NodeBehavior getBehavior() {
            return behavior;
        }

        public void changeType(SensorType newType) {
            behavior.changeType(newType);
        }
    }

    public static class Control extends Node {
        private final ControlBehavior behavior;

        protected Control(Sensor sensor, SensorType type) {
            super(sensor, type);
            this.behavior = new ControlBehavior(sensor);
        }

        public void changeId(SensorId id) {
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

        protected Slave(Sensor sensor, SensorType type) {
            super(sensor, type);
            this.behavior = new SlaveBehavior(sensor);
        }

        @Override
        public SlaveBehavior getBehavior() {
            return behavior;
        }
    }

    public static class Master extends Slave {
        // @SuppressWarnings("unused")
        private final MasterBehavior behavior;

        protected Master(Sensor sensor, SensorType type) {
            super(sensor, type);
            this.behavior = new MasterBehavior(sensor);
        }

        @Override
        public MasterBehavior getBehavior() {
            return behavior;
        }
    }
}
