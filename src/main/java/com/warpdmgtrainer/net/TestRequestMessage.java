package com.warpdmgtrainer.net;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * Cliente -> servidor: pedido de início (action = 1) ou parada (action = 0) do teste.
 * Só é enviado depois que o servidor autorizou via ServerHelloMessage.
 * O servidor decide se atende e é ele quem aplica o dano.
 */
public class TestRequestMessage implements IMessage {
    public int action;
    public float damagePoints;
    public int intervalMs;

    public TestRequestMessage() {}

    public TestRequestMessage(int action, float damagePoints, int intervalMs) {
        this.action = action;
        this.damagePoints = damagePoints;
        this.intervalMs = intervalMs;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        action = buf.readByte();
        damagePoints = buf.readFloat();
        intervalMs = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeByte(action);
        buf.writeFloat(damagePoints);
        buf.writeInt(intervalMs);
    }

    /** Este mod é client-side: o tratamento real deste pacote é responsabilidade do mod/plugin do servidor. */
    public static class Handler implements IMessageHandler<TestRequestMessage, IMessage> {
        @Override
        public IMessage onMessage(TestRequestMessage message, MessageContext ctx) {
            return null;
        }
    }
}
