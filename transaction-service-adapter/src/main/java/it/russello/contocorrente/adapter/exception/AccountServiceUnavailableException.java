package it.russello.contocorrente.adapter.exception;

public class AccountServiceUnavailableException extends RuntimeException {

    public AccountServiceUnavailableException() {
        super("Servizio remoto non disponibile");
    }
}
