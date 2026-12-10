package org.basicos.opendevice.ui;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.widget.ImageView;
import java.io.*;

public final class CustomIcon {
    public static final int PICK=481;
    private static final String FILE="custom-icon.png";
    private CustomIcon(){}
    public static void choose(Activity a){Intent i=new Intent(Intent.ACTION_GET_CONTENT);i.setType("image/*");i.addCategory(Intent.CATEGORY_OPENABLE);a.startActivityForResult(Intent.createChooser(i,"Select icon"),PICK);}
    public static Bitmap load(Activity a){return BitmapFactory.decodeFile(new File(a.getFilesDir(),FILE).getPath());}
    public static void show(Activity a,ImageView v){Bitmap b=load(a);if(b!=null)v.setImageBitmap(b);else v.setImageDrawable(MaterialIcons.drawable(a,"SOC",android.graphics.Color.WHITE,32));}
    public static void reset(Activity a){new File(a.getFilesDir(),FILE).delete();}
    public static boolean save(Activity a,Uri uri){if(uri==null)return false;Bitmap b=null;File tmp=new File(a.getFilesDir(),FILE+".tmp");
        try{BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;InputStream in=a.getContentResolver().openInputStream(uri);try{BitmapFactory.decodeStream(in,null,o);}finally{if(in!=null)in.close();}if(o.outWidth<=0||o.outHeight<=0)return false;int sample=1;while(Math.max(o.outWidth,o.outHeight)/sample>256&&sample<65536)sample*=2;o.inJustDecodeBounds=false;o.inSampleSize=sample;in=a.getContentResolver().openInputStream(uri);try{b=BitmapFactory.decodeStream(in,null,o);}finally{if(in!=null)in.close();}if(b==null)return false;FileOutputStream out=new FileOutputStream(tmp);try{if(!b.compress(Bitmap.CompressFormat.PNG,100,out))return false;}finally{out.close();}return tmp.renameTo(new File(a.getFilesDir(),FILE));}catch(Exception e){return false;}catch(OutOfMemoryError e){return false;}finally{if(b!=null)b.recycle();tmp.delete();}}
}
