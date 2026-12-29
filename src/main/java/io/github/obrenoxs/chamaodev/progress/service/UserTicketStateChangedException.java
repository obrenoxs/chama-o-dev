package io.github.obrenoxs.chamaodev.progress.service;

class UserTicketStateChangedException extends RuntimeException {

    UserTicketStateChangedException(String message) {
        super(message);
    }
}
