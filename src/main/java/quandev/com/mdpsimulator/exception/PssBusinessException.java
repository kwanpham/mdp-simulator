package quandev.com.mdpsimulator.exception;

import lombok.Getter;

@Getter
public class PssBusinessException extends RuntimeException {

    private final String code;

    public PssBusinessException(String code, String message) {
        super(message);
        this.code = code;
    }
}
