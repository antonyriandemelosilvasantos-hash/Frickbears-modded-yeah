package mod.menu;
import android.app.*; import android.content.*; import android.database.Cursor; import android.net.Uri; import android.os.*;
import android.graphics.*; import android.graphics.drawable.*; import android.view.*; import android.widget.*;
import java.io.*; import java.util.*;

public class Menu extends ContentProvider implements Application.ActivityLifecycleCallbacks {
  static class Spot { byte[] pat; boolean[] care; int pos; byte[] off, on; }
  static class Item { boolean slider; String name; ArrayList<Spot> spots=new ArrayList<Spot>(); }

  public boolean onCreate(){ ((Application)getContext().getApplicationContext()).registerActivityLifecycleCallbacks(this); return true; }

  static byte[] hex(String h){ byte[] b=new byte[h.length()/2]; for(int i=0;i<b.length;i++) b[i]=(byte)Integer.parseInt(h.substring(i*2,i*2+2),16); return b; }

  // Each line: T|label|pattern|mask|position|off|on  or  S|label|pattern|mask|position
  ArrayList<Item> load(Context c){
    LinkedHashMap<String,Item> items=new LinkedHashMap<String,Item>();
    try{
      BufferedReader r=new BufferedReader(new InputStreamReader(c.getAssets().open("menu.txt"),"UTF-8")); String line;
      while((line=r.readLine())!=null){
        String[] p=line.split("\\|"); if(p.length<5) continue;
        Item it=items.get(p[1]);
        if(it==null){ it=new Item(); it.name=p[1]; it.slider=p[0].equals("S"); items.put(p[1],it); }
        Spot s=new Spot(); s.pat=hex(p[2]); s.care=new boolean[s.pat.length];
        for(int i=0;i<s.care.length;i++) s.care[i]=p[3].charAt(i)=='x';
        s.pos=Integer.parseInt(p[4]);
        if(!it.slider){ s.off=hex(p[5]); s.on=hex(p[6]); }
        it.spots.add(s);
      }
      r.close();
    }catch(Exception e){}
    return new ArrayList<Item>(items.values());
  }

  public void onActivityResumed(final Activity a){
    final ViewGroup root=(ViewGroup)a.getWindow().getDecorView();
    if(root.findViewWithTag("modmenu")!=null) return;
    LinearLayout box=new LinearLayout(a); box.setOrientation(LinearLayout.VERTICAL); box.setTag("modmenu");
    final ImageView button=new ImageView(a);
    try{ button.setImageDrawable(a.getPackageManager().getApplicationIcon(a.getPackageName())); }catch(Exception e){ button.setBackgroundColor(Color.RED); }
    LinearLayout panel=new LinearLayout(a); panel.setOrientation(LinearLayout.VERTICAL);
    GradientDrawable bg=new GradientDrawable(); bg.setColor(0xEE120808); bg.setStroke(6,0xFFB58A3C); panel.setBackground(bg); panel.setPadding(30,30,30,30);
    final ScrollView scroll=new ScrollView(a); scroll.addView(panel); scroll.setVisibility(View.GONE);
    TextView title=new TextView(a); title.setText("FRICKBEARS MENU"); title.setTextColor(0xFFFFD36B); title.setTypeface(Typeface.MONOSPACE,Typeface.BOLD); panel.addView(title);
    final TextView status=new TextView(a); status.setTextColor(Color.LTGRAY);
    for(final Item it:load(a)){
      if(it.slider){
        final TextView label=new TextView(a); label.setTextColor(Color.WHITE); label.setText(it.name+": 1"); panel.addView(label);
        SeekBar bar=new SeekBar(a); bar.setMax(98); panel.addView(bar,new LinearLayout.LayoutParams(600,-2));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
          public void onProgressChanged(SeekBar b,int v,boolean u){ label.setText(it.name+": "+(v+1)); }
          public void onStartTrackingTouch(SeekBar b){}
          public void onStopTrackingTouch(SeekBar b){ run(a,status,it,false,b.getProgress()+1); }
        });
      } else {
        Switch sw=new Switch(a); sw.setText(it.name+"  "); sw.setTextColor(Color.WHITE); panel.addView(sw);
        sw.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){
          public void onCheckedChanged(CompoundButton b,boolean on){ run(a,status,it,on,0); }
        });
      }
    }
    panel.addView(status);
    button.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){ scroll.setVisibility(scroll.getVisibility()==View.GONE?View.VISIBLE:View.GONE); }});
    box.addView(button,new LinearLayout.LayoutParams(130,130)); box.addView(scroll,new LinearLayout.LayoutParams(-2,-2));
    root.addView(box,new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.LEFT));
    final Handler h=new Handler(); h.post(new Runnable(){ float hue=0; public void run(){ hue=(hue+4)%360; button.setColorFilter(Color.HSVToColor(new float[]{hue,0.8f,1f}),PorterDuff.Mode.MULTIPLY); h.postDelayed(this,40); }});
  }

  void run(final Activity a,final TextView status,final Item it,final boolean on,final int value){
    status.setText("Working...");
    new Thread(new Runnable(){ public void run(){
      final String r=apply(it,on,value);
      a.runOnUiThread(new Runnable(){ public void run(){ status.setText(r); }});
    }}).start();
  }

  synchronized String apply(Item it,boolean on,int value){
    try{
      RandomAccessFile m=new RandomAccessFile("/proc/self/mem","rw");
      int done=0;
      for(Spot s:it.spots){
        for(long at:find(m,s)){
          try{ m.seek(at+s.pos); if(it.slider) m.write(value); else m.write(on?s.on:s.off); done++; }catch(IOException x){}
        }
      }
      m.close();
      if(done==0) return it.name+": game code not found";
      return it.name+(it.slider?" x"+value:(on?" ON":" OFF"))+" ("+done+")";
    }catch(Exception e){ return "Error: "+e.getMessage(); }
  }

  ArrayList<Long> find(RandomAccessFile m,Spot s) throws IOException {
    ArrayList<Long> hits=new ArrayList<Long>();
    BufferedReader r=new BufferedReader(new FileReader("/proc/self/maps")); String line; byte[] buf=new byte[1<<20];
    int len=s.pat.length;
    while((line=r.readLine())!=null){
      String[] p=line.split(" +"); if(!p[1].startsWith("r")) continue;
      if(p.length>5 && (p[5].startsWith("/dev") || p[5].startsWith("[v") || p[5].contains("dalvik"))) continue;
      String[] range=p[0].split("-"); long from=Long.parseLong(range[0],16), to=Long.parseLong(range[1],16);
      for(long at=from; at<to; at+=buf.length-len){
        int n;
        try{ m.seek(at); n=m.read(buf,0,(int)Math.min(buf.length,to-at)); }catch(IOException x){ break; }
        for(int i=0;i+len<=n;i+=4){
          int j=0; while(j<len && (!s.care[j] || buf[i+j]==s.pat[j])) j++;
          if(j==len && !hits.contains(at+i)) hits.add(at+i);
        }
      }
    }
    r.close(); return hits;
  }

  public void onActivityCreated(Activity a,Bundle b){} public void onActivityStarted(Activity a){} public void onActivityPaused(Activity a){}
  public void onActivityStopped(Activity a){} public void onActivitySaveInstanceState(Activity a,Bundle b){} public void onActivityDestroyed(Activity a){}
  public Cursor query(Uri u,String[] p,String s,String[] a,String o){return null;} public String getType(Uri u){return null;}
  public Uri insert(Uri u,ContentValues v){return null;} public int delete(Uri u,String s,String[] a){return 0;} public int update(Uri u,ContentValues v,String s,String[] a){return 0;}
}
