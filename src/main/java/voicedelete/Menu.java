package voicedelete;
import com.terraformersmc.modmenu.api.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import java.util.List;

public class Menu implements ModMenuApi {
 public ConfigScreenFactory<?> getModConfigScreenFactory(){return Settings::new;}
 static class Settings extends Screen {
  final Screen parent;
  Settings(Screen p){super(Component.literal("VoiceDelete microphone"));parent=p;}
  protected void init(){
   int x=width/2-150,y=height/2-60;
   addRenderableWidget(Button.builder(Component.literal("Listening: "+(Client.enabled?"ON":"OFF")),b->{Client.enabled=!Client.enabled;Client.stop();Client.status="Idle";Client.save();b.setMessage(Component.literal("Listening: "+(Client.enabled?"ON":"OFF")));}).bounds(x,y,300,20).build());
   addRenderableWidget(Button.builder(Component.literal("Mic: "+(Client.microphone.isEmpty()?"System default":Client.microphone)),b->{List<String> list=Client.microphones();Client.microphone=list.get((list.indexOf(Client.microphone)+1)%list.size());Client.stop();Client.status="Idle";Client.save();b.setMessage(Component.literal("Mic: "+(Client.microphone.isEmpty()?"System default":Client.microphone)));}).bounds(x,y+24,300,20).build());
   addRenderableWidget(Button.builder(Component.literal("Status: "+Client.status),b->b.setMessage(Component.literal("Status: "+Client.status))).bounds(x,y+48,300,20).build());
   addRenderableWidget(Button.builder(Component.literal("Done"),b->onClose()).bounds(x,y+72,300,20).build());
  }
  public void onClose(){Minecraft.getInstance().setScreen(parent);}
 }
}
