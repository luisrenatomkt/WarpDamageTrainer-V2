package com.warpdmgtrainer.net;

import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

/**
 * Integração opcional com servidores (Modo B).
 *
 * O cliente NUNCA envia nada por conta própria: só responde depois de receber o "hello" do servidor
 * (ServerHelloMessage). Sem esse anúncio o mod funciona apenas como monitor de dano real.
 */
public final class ServerBridge {
    public static final String CHANNEL = "warpdmgtrainer";
    public static final int PROTOCOL = 1;

    private static SimpleNetworkWrapper network;
    private static volatile boolean authorized = false;

    private ServerBridge() {}

    public static void init() {
        network = NetworkRegistry.INSTANCE.newSimpleChannel(CHANNEL);
        network.registerMessage(ServerHelloMessage.Handler.class, ServerHelloMessage.class, 0, Side.CLIENT);
        network.registerMessage(TestRequestMessage.Handler.class, TestRequestMessage.class, 1, Side.SERVER);
    }

    public static boolean isAuthorized() { return authorized; }

    static void setAuthorized(boolean value) { authorized = value; }

    public static void reset() { authorized = false; }

    public static void sendStart(int damagePoints, int intervalMs) {
        if (authorized && network != null) {
            network.sendToServer(new TestRequestMessage(1, damagePoints, intervalMs));
        }
    }

    public static void sendStop() {
        if (authorized && network != null) {
            network.sendToServer(new TestRequestMessage(0, 0F, 0));
        }
    }
}
