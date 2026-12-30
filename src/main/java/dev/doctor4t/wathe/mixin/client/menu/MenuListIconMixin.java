package dev.doctor4t.wathe.mixin.client.menu;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.doctor4t.wathe.client.gui.menu.MenuTheme;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.text.Text;
import net.minecraft.world.level.storage.LevelSummary;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerServerListWidget;
import net.minecraft.client.gui.screen.pack.PackListWidget;
import net.minecraft.client.gui.screen.world.WorldListWidget;
import net.minecraft.client.gui.widget.EntryListWidget;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

/** 图标在卡片内留白，使用原纹理和原交互热区。仅调整左侧 32×32 的预览内容。 */
final class MenuListIconMixin {
    private MenuListIconMixin() {
    }

    @Mixin({MultiplayerServerListWidget.class, WorldListWidget.class})
    abstract static class ArchiveSize {
        @Inject(method="getRowWidth", at=@At("RETURN"), cancellable=true)
        private void wathe$archiveWidth(CallbackInfoReturnable<Integer> cir) {
            // 唯一的行宽来源。滚动条、选中框、状态图标和原版命中一起更新，其他列表原样返回。
            int original=cir.getReturnValueI();
            int width=MenuTheme.travelRowWidth((EntryListWidget<?>)(Object)this,original);
            if (width!=original) cir.setReturnValue(width);
        }
    }

    @Mixin(WorldListWidget.class)
    abstract static class WorldFilter {
        @Inject(method="showSummaries",at=@At("TAIL"))
        private void wathe$releaseStaleSelection(String query,java.util.List<LevelSummary> summaries,CallbackInfo ci) {
            var worlds=(WorldListWidget)(Object)this;
            if (!MenuTheme.travelRows(worlds)) return;
            // 原版 clearEntries 直接清空 selected，未通知 SelectWorldScreen 更新按钮。
            // 只对当前卷宗同步真实的空选择。搜索后缩短的列表同时回收过大的滚动量，退出世界的快照稍后再恢复。
            if (worlds.getSelectedOrNull()==null) worlds.setSelected(null);
            worlds.refreshScroll();
        }
    }

    @Mixin(WorldListWidget.WorldEntry.class)
    abstract static class ArchiveInk {
        @Shadow @Final private LevelSummary level;
        @Unique private boolean wathe$twoColumns;

        @Inject(method="render",at=@At("HEAD"))
        private void wathe$measureSummary(DrawContext ctx,int index,int y,int x,int width,int height,int mouseX,
                                          int mouseY,boolean hover,float delta,CallbackInfo ci) {
            // 仅在版本 / 游戏模式信息能完整放入左栏时，才把文件夹和时间移往右侧。
            // 版本不兼容的长告警继续使用三行，文字的样式、访问权限和原版悬停提示不改变。
            int available=MenuTheme.currentArchiveWidth()-44;
            var font=net.minecraft.client.MinecraftClient.getInstance().textRenderer;
            wathe$twoColumns=available>=178 && font.getWidth(level.getDetails())*.80F<available*.56F;
        }

        @WrapOperation(method="render",at=@At(value="INVOKE",
                target="Lnet/minecraft/client/gui/DrawContext;drawText(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;IIIZ)I"),
                require=0)
        private int wathe$worldInk(DrawContext ctx, TextRenderer font,String value,int x,int y,
                                   int color,boolean shadow,Operation<Integer> original) {
            int available=MenuTheme.currentArchiveWidth()-44;
            if (available<=0) return original.call(ctx,font,value,x,y,color,shadow);
            boolean detail=(color&0xFFFFFF)==0x808080;
            int width=font.getWidth(value);
            float area=available*(wathe$twoColumns?(detail?.405F:.56F):1F);
            float scale=Math.min(detail?(wathe$twoColumns?.76F:.87F):1F,area/Math.max(1,width));
            // 极长文件夹只缩略前半段，保留结尾的实际日期，绝不把路径或时间改写回存档。
            if (scale<.71F) {
                scale=.71F;
                int room=Math.max(1,(int)(area/scale)-font.getWidth("…"));
                value=detail?"…"+font.trimToWidth(value,room,true):font.trimToWidth(value,room)+"…";
                width=font.getWidth(value);
            }
            float dx=wathe$twoColumns && detail?available-width*scale:0;
            float dy=wathe$twoColumns?(detail?.45F:3.6F):0;
            var m=ctx.getMatrices();
            m.push();
            try {
                m.translate(x+dx,y+dy,0);
                m.scale(scale,scale,1);
                return original.call(ctx,font,value,0,0,detail?0xFFDEBCC0:0xFFFFE8CD,shadow);
            } finally {
                m.pop();
            }
        }

        @WrapOperation(method="render",at=@At(value="INVOKE",
                target="Lnet/minecraft/client/gui/DrawContext;drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/Text;IIIZ)I"),
                require=0)
        private int wathe$worldTextInk(DrawContext ctx,TextRenderer font,Text value,int x,int y,
                                       int color,boolean shadow,Operation<Integer> original) {
            int available=MenuTheme.currentArchiveWidth()-44;
            if (available<=0) return original.call(ctx,font,value,x,y,color,shadow);
            int tint=(color&0xFFFFFF)==0x808080?0xFFDCC9D5:color;
            float scale=Math.min(wathe$twoColumns?.80F:.90F,available/(float)Math.max(1,font.getWidth(value)));
            var m=ctx.getMatrices();
            m.push();
            try {
                m.translate(x,y-(wathe$twoColumns?3.55F:0F),0);
                m.scale(scale,scale,1);
                return original.call(ctx,font,value,0,0,tint,shadow);
            } finally {
                m.pop();
            }
        }
    }

    @Mixin({PackListWidget.ResourcePackEntry.class, WorldListWidget.WorldEntry.class})
    abstract static class PackAndWorld {
        @WrapOperation(method = "render", at = @At(value = "INVOKE",
                target = "Lnet/minecraft/client/gui/DrawContext;drawTexture(Lnet/minecraft/util/Identifier;IIFFIIII)V"))
        private void wathe$insetPackOrWorldIcon(DrawContext context, Identifier texture, int x, int y, float u, float v,
                                                int width, int height, int textureWidth, int textureHeight,
                                                Operation<Void> original) {
            if (MenuTheme.insetsListIcons() && width == 32 && height == 32) {
                context.drawTexture(texture, x + 3, y + 2, 26, 26, u, v, width, height, textureWidth, textureHeight);
            } else {
                original.call(context, texture, x, y, u, v, width, height, textureWidth, textureHeight);
            }
        }
    }

    @Mixin(MultiplayerServerListWidget.ServerEntry.class)
    abstract static class Server {
        @Shadow @Final private ServerInfo server;

        @ModifyArg(method="render", at=@At(value="INVOKE",
                target="Lnet/minecraft/client/gui/DrawContext;drawText(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;IIIZ)I"),
                index=1,require=0)
        private String wathe$fitServerName(String label) {
            int width=MenuTheme.currentArchiveWidth();
            if (width<=0 || !label.equals(server.name)) return label;
            var font=net.minecraft.client.MinecraftClient.getInstance().textRenderer;
            // 保留原生版本、人数和举报状态图标的空间。仅对可见名称做省略，编辑与连接仍取原始值。
            int extra=server.playerCountLabel==null?0:font.getWidth(server.playerCountLabel);
            int limit=Math.max(38,width-74-extra);
            return font.getWidth(label)<=limit?label:font.trimToWidth(label,limit-font.getWidth("…"))+"…";
        }

        // 仅调整原版提供的默认底色。服务端自定义 MOTD 的样式、字符、换行、字体和链接仍交给
        // TextRenderer / Modern UI。若别的模组改写了调用点，直接沿用对方绘制。
        @ModifyArg(method="render", at=@At(value="INVOKE",
                target="Lnet/minecraft/client/gui/DrawContext;drawText(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;IIIZ)I"),
                index=4, require=0)
        private int wathe$serverNameInk(int original) {
            return MenuTheme.insetsListIcons() && (original & 0xFFFFFF)==0xFFFFFF ? 0xFFFFE8CF : original;
        }

        @ModifyArg(method="render", at=@At(value="INVOKE",
                target="Lnet/minecraft/client/gui/DrawContext;drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/OrderedText;IIIZ)I"),
                index=4, require=0)
        private int wathe$serverDetailInk(int original) {
            return MenuTheme.insetsListIcons() && (original & 0xFFFFFF)==0x808080 ? 0xFFD8C5D0 : original;
        }

        @WrapOperation(method = "draw", at = @At(value = "INVOKE",
                target = "Lnet/minecraft/client/gui/DrawContext;drawTexture(Lnet/minecraft/util/Identifier;IIFFIIII)V"))
        private void wathe$insetServerIcon(DrawContext context, Identifier texture, int x, int y, float u, float v,
                                          int width, int height, int textureWidth, int textureHeight,
                                          Operation<Void> original) {
            if (MenuTheme.insetsListIcons()) MenuTheme.serverPing(context, server, x, y);
            if (MenuTheme.insetsListIcons() && texture.equals(Identifier.ofVanilla("textures/misc/unknown_server.png"))) {
                // 只替换服务器的默认占位图，保留图标上的真实点击操作和 No Chat Reports 的独立状态。
                MenuTheme.emptyServerSeal(context,x,y);
            } else if (MenuTheme.insetsListIcons()) {
                context.drawTexture(texture, x + 3, y + 2, 26, 26, u, v, width, height, textureWidth, textureHeight);
            } else {
                original.call(context, texture, x, y, u, v, width, height, textureWidth, textureHeight);
            }
        }
    }

    @Mixin({PackListWidget.ResourcePackEntry.class, WorldListWidget.WorldEntry.class, MultiplayerServerListWidget.ServerEntry.class})
    abstract static class Controls {
        @ModifyArgs(method = "render", at = @At(value = "INVOKE",
                target = "Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lnet/minecraft/util/Identifier;IIII)V"))
        private void wathe$insetIconActions(Args args) {
            if (MenuTheme.insetsListIcons() && args.<Integer>get(3) == 32 && args.<Integer>get(4) == 32) {
                // 排序、加入和兼容性符号跟随预览留白。右侧延迟与 No Chat Reports 的图标尺寸不受影响。
                args.set(1, args.<Integer>get(1) + 3);
                args.set(2, args.<Integer>get(2) + 2);
                args.set(3, 26);
                args.set(4, 26);
            }
        }

        @ModifyArgs(method = "render", at = @At(value = "INVOKE",
                target = "Lnet/minecraft/client/gui/DrawContext;fill(IIIII)V"))
        private void wathe$insetIconShade(Args args) {
            int x = args.get(0);
            int y = args.get(1);
            if (MenuTheme.insetsListIcons() && args.<Integer>get(2) == x + 32 && args.<Integer>get(3) == y + 32) {
                args.set(0, x + 3);
                args.set(1, y + 2);
                args.set(2, x + 29);
                args.set(3, y + 28);
            }
        }
    }
}
