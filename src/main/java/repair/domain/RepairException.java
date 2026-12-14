package repair.domain;

public class RepairException extends RuntimeException {
    public enum Code { INVALID_REQUEST, TICKET_NOT_FOUND, TECHNICIAN_NOT_FOUND, INVALID_TRANSITION }

    public final Code code;

    public RepairException(Code code) {
        super(code.name());
        this.code = code;
    }
}
