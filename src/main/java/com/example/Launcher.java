package com.example;

import java.net.URI;
import java.util.Map;
import javax.swing.SwingUtilities;
import javax.websocket.ContainerProvider;
import javax.websocket.WebSocketContainer;
import org.glassfish.tyrus.server.Server;

public class Launcher {
    public Launcher() {
    }

    public static void main(String[] args) throws Exception {
        Server servidor = new Server("localhost", 8025, "/ws", (Map)null, new Class[]{ServidorWS.class});
        servidor.start();
        System.out.println("[Launcher] Servidor WebSocket iniciado en ws://localhost:8025/ws/primos");
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            servidor.stop();
            System.out.println("[Launcher] Servidor detenido.");
        }));
        Thread.sleep(500L);
        ClienteWS cliente = new ClienteWS();
        SwingUtilities.invokeAndWait(cliente::buildUI);
        WebSocketContainer contenedor = ContainerProvider.getWebSocketContainer();
        contenedor.connectToServer(cliente, new URI("ws://localhost:8025/ws/primos"));
        System.out.println("[Launcher] Cliente conectado. La aplicación está lista.");
    }
}
