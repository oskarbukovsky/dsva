package cz.ok1job.cvut.dsva;

// import cz.ok1job.cvut.dsva.utils.network.*;
// import cz.ok1job.cvut.dsva.utils.*;
// import cz.ok1job.cvut.dsva.worker.*;
// import cz.ok1job.cvut.dsva.utils.enums.*;
import cz.ok1job.cvut.dsva.utils.Utils.*;
import cz.ok1job.cvut.dsva.utils.*;

public class Main {
    public static void main(String[] args) {
        LOG.setArchive(LOG.ArchiveExtension.GZ);

        LOG.info("Starting program...");
        LOG.debug("Program DIR: " + System.getProperty("user.dir"));
        Runtime.getRuntime().addShutdownHook(new CloseHook());

        try {
            App app = new App();
            app.start();

        } catch (Throwable e) {
            LOG.error("Unexpected error", e, true);
        } finally {
            Utils.CloseApp();
        }
        // byte[] packet = new byte[1];

        // Protocol.ProtocolFields.TYPE.set(packet, Type.MASTER);
        // Protocol.ProtocolFields.MODE.set(packet, Mode.ACTIVE);
        // Protocol.ProtocolFields.STATE.set(packet, State.RUNNING);

        // WorkerPacket packet = WorkerPacket.decode(data);

        // if (packet.type().is(Type.CONTROL)) {
        // }

        // byte[] data = packet.encode();

        // Worker worker = new Worker(WorkerType.SLAVE);
        // worker.invoke(WorkerActions.Node.CHANGE_TYPE, WorkerType.MASTER);
        // LOG.info("Worker uses: " +
        // worker.get(worker.getType()).getClass().getSimpleName());

        // LOG.info("Worker type: " + worker.get(worker.getType()).getType());
        // LOG.info("Worker id: " + worker.get(worker.getType()).getId());
        // worker.invoke("changeId", WorkerId.generate());
        // LOG.info("Worker uses: " +
        // worker.get(worker.getType()).getClass().getSimpleName());
        // LOG.info("Worker type: " + worker.get(worker.getType()).getType());
        // LOG.info("Worker id: " + worker.get(worker.getType()).getId());
        // worker.invoke("changeType", Type.SLAVE);
        // worker.invoke("changeId", WorkerId.generate());
        // LOG.info("Worker uses: " +
        // worker.get(worker.getType()).getClass().getSimpleName());
        // LOG.info("Worker type: " + worker.get(worker.getType()).getType());
        // LOG.info("Worker id: " + worker.get(worker.getType()).getId());
        // worker.receive(worker.send(new byte[(int) Math.pow(2, 2)]));
        // worker.receive(worker.send("test1".getBytes()));
        // Utils.CloseApp();
    }
}