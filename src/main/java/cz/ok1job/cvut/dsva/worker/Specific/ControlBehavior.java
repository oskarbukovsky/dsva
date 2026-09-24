package cz.ok1job.cvut.dsva.worker.Specific;

import cz.ok1job.cvut.dsva.utils.WorkerId;
import cz.ok1job.cvut.dsva.worker.Worker;

public class ControlBehavior extends NodeBehavior {
    public ControlBehavior(Worker worker) {
        super(worker);
    }

    public void changeId(WorkerId id) {
        worker.changeId(id);
    }
}