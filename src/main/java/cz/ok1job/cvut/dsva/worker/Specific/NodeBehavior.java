package cz.ok1job.cvut.dsva.worker.Specific;

import cz.ok1job.cvut.dsva.utils.enums.WorkerType;
import cz.ok1job.cvut.dsva.utils.WorkerId;
import cz.ok1job.cvut.dsva.worker.Worker;

public class NodeBehavior {
    protected final Worker worker;

    public NodeBehavior(Worker worker) {
        this.worker = worker;
    }

    public WorkerType getType() {
        return worker.getType();
    }

    public WorkerId getId() {
        return worker.id();
    }

    public void changeType(WorkerType newType) {
        worker.transformRole(newType);
    }

}