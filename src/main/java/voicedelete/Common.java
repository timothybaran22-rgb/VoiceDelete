package voicedelete;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.network.chat.Component;
import java.util.*;

public class Common implements ModInitializer {
 public record Spoken(String word) implements CustomPacketPayload {
  public static final Type<Spoken> TYPE = new Type<>(Identifier.fromNamespaceAndPath("voicedelete","spoken"));
  public static final StreamCodec<RegistryFriendlyByteBuf,Spoken> CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8,Spoken::word,Spoken::new);
  public Type<Spoken> type(){return TYPE;}
 }
 static String normalize(String s){return s.toLowerCase(Locale.ROOT).replace('_',' ').replaceAll("[^a-z0-9 ]"," ").trim().replaceAll(" +"," ");}
 static Map<String,Block> names(){
  Map<String,Block> m=new HashMap<>();
  for(Block b:BuiltInRegistries.BLOCK){String s=normalize(BuiltInRegistries.BLOCK.getKey(b).getPath());if(s.equals("air")||s.endsWith(" air"))continue;m.put(s,b);if(s.endsWith(" block"))m.putIfAbsent(s.substring(0,s.length()-6),b);}
  for(Block b:BuiltInRegistries.BLOCK){String s=normalize(BuiltInRegistries.BLOCK.getKey(b).getPath());if(s.endsWith(" block"))m.put(s.substring(0,s.length()-6),b);}
  m.put("grass",Blocks.GRASS_BLOCK);return m;
 }
 private final Map<UUID,Long> last=new WeakHashMap<>();
 private Map<String,Block> blocks;
 public void onInitialize(){
  PayloadTypeRegistry.playC2S().register(Spoken.TYPE,Spoken.CODEC);
  ServerPlayNetworking.registerGlobalReceiver(Spoken.TYPE,(payload,ctx)->{
   ServerPlayer p=ctx.player(); if(payload.word().length()>100||p.isSpectator())return;
   if(blocks==null)blocks=names();
   Block b=blocks.get(normalize(payload.word()));if(b==null)return;
   long now=System.currentTimeMillis();if(now-last.getOrDefault(p.getUUID(),0L)<250)return;last.put(p.getUUID(),now);
   ServerLevel w=(ServerLevel)p.level();int x0=p.blockPosition().getX()>>4<<4,z0=p.blockPosition().getZ()>>4<<4;
   BlockPos.MutableBlockPos pos=new BlockPos.MutableBlockPos();int count=0;
   for(int y=w.getMinY();y<=w.getMaxY();y++)for(int x=x0;x<x0+16;x++)for(int z=z0;z<z0+16;z++){pos.set(x,y,z);if(w.getBlockState(pos).is(b)&&w.setBlock(pos,Blocks.AIR.defaultBlockState(),3))count++;}
   p.displayClientMessage(Component.literal("VoiceDelete: "+payload.word()+" ("+count+" removed)"),true);
  });
 }
}
