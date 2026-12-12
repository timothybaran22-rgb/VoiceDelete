package voicedelete;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.vosk.Model;
import org.vosk.Recognizer;
import com.google.gson.JsonParser;
import javax.sound.sampled.*;
import java.nio.file.*;
import java.util.*;

public class Client implements ClientModInitializer {
 static volatile boolean enabled=true;
 static volatile String microphone="";
 static volatile String status="Idle";
 static volatile TargetDataLine active;
 static volatile Thread worker;
 static volatile int generation;
 static final Path CONFIG=FabricLoader.getInstance().getConfigDir().resolve("voicedelete.properties");
 static final Path MODEL=FabricLoader.getInstance().getConfigDir().resolve("vosk-model-small-en-us-0.15");
 static List<String> microphones(){
  List<String> list=new ArrayList<>();list.add("");
  for(Mixer.Info i:AudioSystem.getMixerInfo())if(AudioSystem.getMixer(i).getTargetLineInfo().length>0)list.add(i.getName());
  return list;
 }
 static void save(){try{Properties p=new Properties();p.setProperty("enabled",Boolean.toString(enabled));p.setProperty("microphone",microphone);try(var out=Files.newOutputStream(CONFIG)){p.store(out,"VoiceDelete");}}catch(Exception ignored){}}
 static void stop(){generation++;TargetDataLine l=active;if(l!=null)l.close();status="Off";}
 public void onInitializeClient(){
  try(var in=Files.newInputStream(CONFIG)){Properties p=new Properties();p.load(in);enabled=Boolean.parseBoolean(p.getProperty("enabled","true"));microphone=p.getProperty("microphone","");}catch(Exception ignored){}
  ClientTickEvents.END_CLIENT_TICK.register(mc->{
   boolean ready=enabled&&mc.player!=null&&ClientPlayNetworking.canSend(Common.Spoken.TYPE);
   if(!ready){if(active!=null)stop();return;}
   if(worker==null&&!status.startsWith("Error")){int id=generation;worker=new Thread(()->listen(id),"VoiceDelete microphone");worker.setDaemon(true);worker.start();}
  });
 }
 static void listen(int id){
  try{
   if(!Files.isDirectory(MODEL)){status="Error: English model missing";return;}
   status="Starting";
   AudioFormat format=new AudioFormat(16000,16,1,true,false);
   DataLine.Info info=new DataLine.Info(TargetDataLine.class,format);
   TargetDataLine line=null;
   if(!microphone.isEmpty())for(Mixer.Info m:AudioSystem.getMixerInfo())if(m.getName().equals(microphone)){line=(TargetDataLine)AudioSystem.getMixer(m).getLine(info);break;}
   if(line==null)line=(TargetDataLine)AudioSystem.getLine(info);
   try(Model model=new Model(MODEL.toString());Recognizer rec=new Recognizer(model,16000);TargetDataLine mic=line){
    if(id!=generation)return;mic.open(format);active=mic;mic.start();status="Listening";
    byte[] buffer=new byte[4096];Set<String> names=Common.names().keySet();List<String> ordered=new ArrayList<>(names);ordered.sort(Comparator.comparingInt(String::length).reversed());
    while(enabled&&id==generation&&mic.isOpen()){
     int n=mic.read(buffer,0,buffer.length);if(n<=0)continue;
     if(rec.acceptWaveForm(buffer,n)){
      String speech=Common.normalize(JsonParser.parseString(rec.getResult()).getAsJsonObject().get("text").getAsString());
      String remaining=" "+speech+" ";Set<String> hits=new LinkedHashSet<>();
      for(String name:ordered){String phrase=" "+name+" ";if(remaining.contains(phrase)){hits.add(name);remaining=remaining.replace(phrase," ");}}
      Minecraft.getInstance().execute(()->{if(id!=generation||!enabled||!ClientPlayNetworking.canSend(Common.Spoken.TYPE))return;for(String hit:hits)ClientPlayNetworking.send(new Common.Spoken(hit));});
     }
    }
   }
  }catch(Exception|LinkageError e){if(id==generation)status="Error: "+e.getClass().getSimpleName();}
  finally{active=null;worker=null;}
 }
}
