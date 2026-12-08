package me.simplyran.simplymines.texturepack;

import io.netty.channel.Channel;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.ChannelPipeline;
import net.kyori.adventure.key.Key;
import org.bukkit.event.player.PlayerResourcePackStatusEvent.Status;
import org.jetbrains.annotations.NotNull;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.net.SocketAddress;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

final class PackStatusSniffer {

    interface Sink {
        void status(@NotNull SocketAddress address, @NotNull UUID pack, @NotNull Status status);

        void closed(@NotNull SocketAddress address);
    }

    private static final String HOLDER = "io.papermc.paper.network.ChannelInitializeListenerHolder";
    private static final String LISTENER = "io.papermc.paper.network.ChannelInitializeListener";
    private static final String PACKET = "net.minecraft.network.protocol.common.ServerboundResourcePackPacket";
    private static final String HANDLER_NAME = "simplymines_pack_status";
    private static final String DECODER = "decoder";
    private static final String PACKET_HANDLER = "packet_handler";
    private static final Key KEY = Key.key("simplymines", "pack_status");

    private final Sink sink;
    private final Logger logger;
    private final Set<Channel> channels = ConcurrentHashMap.newKeySet();
    private volatile boolean installed;

    PackStatusSniffer(@NotNull Sink sink, @NotNull Logger logger) {
        this.sink = sink;
        this.logger = logger;
    }

    boolean install() {
        try {
            Class<?> holder = Class.forName(HOLDER);
            Class<?> listenerType = Class.forName(LISTENER);
            Object listener = Proxy.newProxyInstance(listenerType.getClassLoader(), new Class<?>[]{listenerType}, (proxy, method, args) -> switch (method.getName()) {
                case "afterInitChannel" -> {
                    try {
                        inject((Channel) args[0]);
                    } catch (RuntimeException ignored) {
                    }
                    yield null;
                }
                case "hashCode" -> System.identityHashCode(proxy);
                case "equals" -> proxy == args[0];
                case "toString" -> "SimplyMines pack status listener";
                default -> null;
            });
            holder.getMethod("addListener", Key.class, listenerType).invoke(null, KEY, listener);
            installed = true;
            return true;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            logger.log(Level.WARNING, "Could not watch resource pack responses before players join; only in-game pack status is used.", e);
            return false;
        }
    }

    void uninstall() {
        if (!installed) return;
        installed = false;
        try {
            Class.forName(HOLDER).getMethod("removeListener", Key.class).invoke(null, KEY);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
        }
        for (Channel channel : channels) {
            channel.eventLoop().execute(() -> {
                if (channel.pipeline().get(HANDLER_NAME) != null) channel.pipeline().remove(HANDLER_NAME);
            });
        }
        channels.clear();
    }

    private void inject(Channel channel) {
        ChannelPipeline pipeline = channel.pipeline();
        if (pipeline.get(HANDLER_NAME) != null) return;
        Handler handler = new Handler();
        if (pipeline.get(DECODER) != null) pipeline.addAfter(DECODER, HANDLER_NAME, handler);
        else if (pipeline.get(PACKET_HANDLER) != null) pipeline.addBefore(PACKET_HANDLER, HANDLER_NAME, handler);
        else return;
        channels.add(channel);
    }

    private static SocketAddress address(ChannelHandlerContext context) {
        Object connection = context.pipeline().get(PACKET_HANDLER);
        if (connection != null) {
            try {
                Object address = connection.getClass().getMethod("getRemoteAddress").invoke(connection);
                if (address instanceof SocketAddress socket) return socket;
            } catch (ReflectiveOperationException | RuntimeException ignored) {
            }
        }
        return context.channel().remoteAddress();
    }

    private static final class PacketReader {

        private static volatile PacketReader cached;

        private final Class<?> type;
        private final Method id;
        private final Method action;

        private PacketReader(Class<?> type) throws NoSuchMethodException {
            this.type = type;
            this.id = type.getMethod("id");
            this.action = type.getMethod("action");
        }

        static PacketReader of(Class<?> type) throws NoSuchMethodException {
            PacketReader reader = cached;
            if (reader != null && reader.type == type) return reader;
            reader = new PacketReader(type);
            cached = reader;
            return reader;
        }
    }

    private final class Handler extends ChannelInboundHandlerAdapter {

        @Override
        public void channelRead(ChannelHandlerContext context, Object message) throws Exception {
            if (message != null && PACKET.equals(message.getClass().getName())) read(context, message);
            super.channelRead(context, message);
        }

        @Override
        public void channelInactive(ChannelHandlerContext context) throws Exception {
            channels.remove(context.channel());
            SocketAddress address = address(context);
            if (address != null) sink.closed(address);
            super.channelInactive(context);
        }

        private void read(ChannelHandlerContext context, Object message) {
            try {
                PacketReader reader = PacketReader.of(message.getClass());
                UUID pack = (UUID) reader.id.invoke(message);
                Status status = Status.valueOf(((Enum<?>) reader.action.invoke(message)).name());
                SocketAddress address = address(context);
                if (pack != null && address != null) sink.status(address, pack, status);
            } catch (ReflectiveOperationException | RuntimeException ignored) {
            }
        }
    }
}
