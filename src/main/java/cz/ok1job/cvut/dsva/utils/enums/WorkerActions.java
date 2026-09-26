package cz.ok1job.cvut.dsva.utils.enums;

public final class WorkerActions {
    private WorkerActions() {
    }

    public interface Action {
        String methodName();
    }

    public enum Node implements Action {
        GET_TYPE("getType"),
        GET_ID("getId"),
        CHANGE_TYPE("changeType");

        private final String methodName;

        Node(String methodName) {
            this.methodName = methodName;
        }

        @Override
        public String methodName() {
            return methodName;
        }
    }

    public enum Control implements Action {
        CHANGE_ID("changeId");

        private final String methodName;

        Control(String methodName) {
            this.methodName = methodName;
        }

        @Override
        public String methodName() {
            return methodName;
        }
    }
}
