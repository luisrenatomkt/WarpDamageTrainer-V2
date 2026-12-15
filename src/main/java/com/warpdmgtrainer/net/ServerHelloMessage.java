package com.warpdmgtrainer.net;

import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** Servidor -> cliente: o servidor anuncia que suporta e autoriza o teste. */
public class ServerHelloMessage implements IMessage {
    public int protocolVersion;
    public boolean testsAllowed;

    public ServerHelloMessage() {}

    public ServerHelloMessage(int protocolVersion, boolean testsAllowed) {
        this.protocolVersion = protocolVersion;
        this.testsAllowed = testsAllowed;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        protocolVersion = buf.readInt();
        testsAllowed = buf.readBoolean();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(protocolVersion);
        buf.writeBoolean(testsAllowed);
    }

    public static class Handler implements IMessageHandler<ServerHelloMessage, IMessage> {
        @Override
        public IMessage onMessage(final ServerHelloMessage message, MessageContext ctx) {
            Minecraft.getMinecraft().addScheduledTask(new Runnable() {
                @Override
                public void run() {
                    ServerBridge.setAuthorized(message.testsAllowed && message.protocolVersion == ServerBridge.PROTOCOL);
                }
            });
            return null;
        }
    }
}
