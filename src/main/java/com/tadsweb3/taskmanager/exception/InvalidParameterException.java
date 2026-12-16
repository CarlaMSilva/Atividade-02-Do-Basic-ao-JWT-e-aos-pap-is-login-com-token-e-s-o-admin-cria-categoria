package com.tadsweb3.taskmanager.exception;

/**
 * Parâmetro de consulta com valor que a API não aceita (por exemplo, sortBy fora da lista permitida).
 * É erro de quem chamou: o GlobalExceptionHandler responde 400.
 */
public class InvalidParameterException extends RuntimeException {
    public InvalidParameterException(String parametro, String motivo) {
        super("Invalid value for parameter '" + parametro + "': " + motivo);
    }
}
