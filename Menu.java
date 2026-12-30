package mod.menu;
import android.app.*; import android.content.*; import android.database.Cursor; import android.net.Uri; import android.os.*;
import android.graphics.*; import android.graphics.drawable.*; import android.view.*; import android.widget.*;
import java.io.*; import java.util.*;

public class Menu extends ContentProvider implements Application.ActivityLifecycleCallbacks {
  static final byte[] PRE={(byte)192,(byte)98,(byte)0,(byte)0,(byte)0,(byte)0,(byte)69,(byte)7}, POST={(byte)1,(byte)0,(byte)15,(byte)132,(byte)0,(byte)0,(byte)84,(byte)7};
  static final byte[] OFF={(byte)4,0,0,(byte)0xB8}, ON={0,0,4,(byte)0x9E};
  long addr=-1;
  public boolean onCreate(){ ((Application)getContext().getApplicationContext()).registerActivityLifecycleCallbacks(this); return true; }

  public void onActivityResumed(final Activity a){
    final ViewGroup root=(ViewGroup)a.getWindow().getDecorView();
    if(root.findViewWithTag("modmenu")!=null) return;
    final LinearLayout box=new LinearLayout(a); box.setOrientation(LinearLayout.VERTICAL); box.setTag("modmenu");
    final ImageView button=new ImageView(a);
    try{ button.setImageDrawable(a.getPackageManager().getApplicationIcon(a.getPackageName())); }catch(Exception e){ button.setBackgroundColor(Color.RED); }
    final LinearLayout panel=new LinearLayout(a); panel.setOrientation(LinearLayout.VERTICAL);
    GradientDrawable bg=new GradientDrawable(); bg.setColor(0xEE120808); bg.setStroke(6,0xFFB58A3C); panel.setBackground(bg); panel.setPadding(30,30,30,30); panel.setVisibility(View.GONE);
    TextView title=new TextView(a); title.setText("FRICKBEARS MENU"); title.setTextColor(0xFFFFD36B); title.setTypeface(Typeface.MONOSPACE,Typeface.BOLD); panel.addView(title);
    final Switch god=new Switch(a); god.setText("Godmode  "); god.setTextColor(Color.WHITE); panel.addView(god);
    final TextView status=new TextView(a); status.setTextColor(Color.LTGRAY); panel.addView(status);
    god.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener(){ public void onCheckedChanged(CompoundButton b,final boolean on){
      status.setText("Working...");
      new Thread(new Runnable(){ public void run(){ final String r=set(on); a.runOnUiThread(new Runnable(){ public void run(){ status.setText(r); }}); }}).start();
    }});
    button.setOnClickListener(new View.OnClickListener(){ public void onClick(View v){ panel.setVisibility(panel.getVisibility()==View.GONE?View.VISIBLE:View.GONE); }});
    box.addView(button,new LinearLayout.LayoutParams(130,130)); box.addView(panel,new LinearLayout.LayoutParams(-2,-2));
    root.addView(box,new android.widget.FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.LEFT));
    final Handler h=new Handler(); h.post(new Runnable(){ float hue=0; public void run(){ hue=(hue+4)%360; button.setColorFilter(Color.HSVToColor(new float[]{hue,0.8f,1f}),PorterDuff.Mode.MULTIPLY); h.postDelayed(this,40); }});
  }

  synchronized String set(boolean on){
    try{
      RandomAccessFile m=new RandomAccessFile("/proc/self/mem","rw");
      if(addr<0) addr=find(m);
      if(addr<0){ m.close(); return "Game code not found"; }
      m.seek(addr); m.write(on?ON:OFF); m.close();
      return on?"Godmode ON":"Godmode OFF";
    }catch(Exception e){ return "Error: "+e.getMessage(); }
  }

  long find(RandomAccessFile m) throws IOException {
    BufferedReader r=new BufferedReader(new FileReader("/proc/self/maps")); String line; byte[] buf=new byte[1<<20];
    int len=PRE.length+4+POST.length;
    while((line=r.readLine())!=null){
      String[] p=line.split(" +"); if(!p[1].startsWith("rw")) continue;
      if(p.length>5 && (p[5].startsWith("/dev") || p[5].contains("dalvik"))) continue;
      String[] range=p[0].split("-"); long s=Long.parseLong(range[0],16), e=Long.parseLong(range[1],16);
      for(long at=s; at<e; at+=buf.length-len){
        int n;
        try{ m.seek(at); n=m.read(buf,0,(int)Math.min(buf.length,e-at)); }catch(IOException x){ break; }
        for(int i=0;i+len<=n;i+=4) if(match(buf,i,PRE) && match(buf,i+PRE.length+4,POST) && (match(buf,i+PRE.length,OFF)||match(buf,i+PRE.length,ON))){ r.close(); return at+i+PRE.length; }
      }
    }
    r.close(); return -1;
  }
  static boolean match(byte[] b,int i,byte[] k){ for(int j=0;j<k.length;j++) if(b[i+j]!=k[j]) return false; return true; }

  public void onActivityCreated(Activity a,Bundle b){} public void onActivityStarted(Activity a){} public void onActivityPaused(Activity a){}
  public void onActivityStopped(Activity a){} public void onActivitySaveInstanceState(Activity a,Bundle b){} public void onActivityDestroyed(Activity a){}
  public Cursor query(Uri u,String[] p,String s,String[] a,String o){return null;} public String getType(Uri u){return null;}
  public Uri insert(Uri u,ContentValues v){return null;} public int delete(Uri u,String s,String[] a){return 0;} public int update(Uri u,ContentValues v,String s,String[] a){return 0;}
}
