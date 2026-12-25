package dev.whatsupdoc.checks;

import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;

/** What a connection attempt tells about a port. */
enum PortAnswer {
    OPEN,
    /** The host refused the connection. */
    REFUSED,
    /** Nothing came back in time, as behind a firewall that drops packets. */
    SILENT,
    /** The network failed, so nothing is known about the port. */
    UNREACHABLE;

    static PortAnswer of(IOException failure) {
        if (failure instanceof SocketTimeoutException) {
            return SILENT;
        }
        return failure instanceof ConnectException ? REFUSED : UNREACHABLE;
    }
}
