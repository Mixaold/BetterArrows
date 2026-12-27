package net.betterarrows;

import io.netty.buffer.ByteBuf;
import net.betterarrows.client.BetterArrows112Client;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public final class ArrowStuckPacket112 implements IMessage {
	public long hitId;
	public int targetEntityId;
	public double ox, oy, oz;
	public double dx, dy, dz;
	public float bodyYaw;

	public ArrowStuckPacket112() {
	}

	public ArrowStuckPacket112(long hitId, int targetEntityId,
			double ox, double oy, double oz, double dx, double dy, double dz, float bodyYaw) {
		this.hitId = hitId;
		this.targetEntityId = targetEntityId;
		this.ox = ox;
		this.oy = oy;
		this.oz = oz;
		this.dx = dx;
		this.dy = dy;
		this.dz = dz;
		this.bodyYaw = bodyYaw;
	}

	@Override
	public void toBytes(ByteBuf buf) {
		buf.writeLong(hitId);
		buf.writeInt(targetEntityId);
		buf.writeDouble(ox);
		buf.writeDouble(oy);
		buf.writeDouble(oz);
		buf.writeDouble(dx);
		buf.writeDouble(dy);
		buf.writeDouble(dz);
		buf.writeFloat(bodyYaw);
	}

	@Override
	public void fromBytes(ByteBuf buf) {
		hitId = buf.readLong();
		targetEntityId = buf.readInt();
		ox = buf.readDouble();
		oy = buf.readDouble();
		oz = buf.readDouble();
		dx = buf.readDouble();
		dy = buf.readDouble();
		dz = buf.readDouble();
		bodyYaw = buf.readFloat();
	}

	public static final class Handler implements IMessageHandler<ArrowStuckPacket112, IMessage> {
		@Override
		@SideOnly(Side.CLIENT)
		public IMessage onMessage(ArrowStuckPacket112 msg, MessageContext ctx) {
			Minecraft.getMinecraft().addScheduledTask(() -> BetterArrows112Client.onArrowStuck(msg));
			return null;
		}
	}
}
