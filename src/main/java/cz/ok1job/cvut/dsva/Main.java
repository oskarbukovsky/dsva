package cz.ok1job.cvut.dsva;

// import cz.ok1job.cvut.dsva.utils.network.*;
// import cz.ok1job.cvut.dsva.utils.*;
import cz.ok1job.cvut.dsva.worker.*;
import cz.ok1job.cvut.dsva.utils.enums.Type;

public class Main {
    public static void main(String[] args) {

        // byte[] packet = new byte[1];

        // Protocol.ProtocolFields.TYPE.set(packet, Type.MASTER);
        // Protocol.ProtocolFields.MODE.set(packet, Mode.ACTIVE);
        // Protocol.ProtocolFields.STATE.set(packet, State.RUNNING);

        // WorkerPacket packet = WorkerPacket.decode(data);

        // if (packet.type().is(Type.CONTROL)) {
        // }

        // byte[] data = packet.encode();

        Worker worker = new Worker(Type.SLAVE);
        // worker.invoke("changeType", Type.MASTER);
        // System.out.println("Worker uses: " +
        // worker.get(worker.getType()).getClass().getSimpleName());
        System.out.println("Worker type: " + worker.get(worker.getType()).getType());
        System.out.println("Worker id:   " + worker.get(worker.getType()).getId());
        // worker.invoke("changeId", WorkerId.generate());
        // System.out.println("Worker uses: " +
        // worker.get(worker.getType()).getClass().getSimpleName());
        // System.out.println("Worker type: " + worker.get(worker.getType()).getType());
        // System.out.println("Worker id: " + worker.get(worker.getType()).getId());
        // worker.invoke("changeType", Type.SLAVE);
        // worker.invoke("changeId", WorkerId.generate());
        // System.out.println("Worker uses: " +
        // worker.get(worker.getType()).getClass().getSimpleName());
        // System.out.println("Worker type: " + worker.get(worker.getType()).getType());
        // System.out.println("Worker id: " + worker.get(worker.getType()).getId());

        worker.receive(worker.send(new byte[(int) Math.pow(2, 2)]));
    }
}