package com.ibrahim.telenorquizauto;
import android.content.*;import android.database.*;import android.net.Uri;import android.os.ParcelFileDescriptor;import android.provider.OpenableColumns;import java.io.*;
// v2.10 fixes: canonical-path containment (H18), non-null cursor on
// error (H18/M42), proper UnsupportedOperationException for writes (M42).
public class UpdateFileProvider extends ContentProvider{
 public boolean onCreate(){return true;}
 private File resolveFile(Uri u)throws FileNotFoundException{
  String name=u==null?null:u.getLastPathSegment();
  if(name==null||name.isEmpty()||name.contains("/")||name.contains("\\")||name.contains(".."))throw new FileNotFoundException("Invalid path");
  try{
   File dir=new File(getContext().getCacheDir(),"updates").getCanonicalFile();
   File f=new File(dir,name).getCanonicalFile();
   // Fixes H18: canonical containment, not just string checks.
   if(!f.getPath().startsWith(dir.getPath()+File.separator))throw new FileNotFoundException("Invalid path");
   if(!f.exists()||!f.isFile())throw new FileNotFoundException(name);
   return f;
  }catch(FileNotFoundException e){throw e;}catch(Exception e){throw new FileNotFoundException("Invalid path");}
 }
 public ParcelFileDescriptor openFile(Uri u,String m)throws FileNotFoundException{
  return ParcelFileDescriptor.open(resolveFile(u),ParcelFileDescriptor.MODE_READ_ONLY);
 }
 public String getType(Uri u){return "application/vnd.android.package-archive";}
 // PackageInstaller on Android 11-15 queries DISPLAY_NAME and SIZE.
 public Cursor query(Uri u,String[] proj,String s,String[] a,String o){
  // Fixes H18: never return null (PackageInstaller may not handle it).
  String[] cols=(proj==null||proj.length==0)?new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE}:proj;
  try{
   File f=resolveFile(u);
   MatrixCursor c=new MatrixCursor(cols,1);
   Object[] row=new Object[cols.length];
   for(int i=0;i<cols.length;i++){
    if(OpenableColumns.DISPLAY_NAME.equals(cols[i]))row[i]=f.getName();
    else if(OpenableColumns.SIZE.equals(cols[i]))row[i]=f.length();
   }
   c.addRow(row);
   return c;
  }catch(Exception e){return new MatrixCursor(cols,0);}
 }
 public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException("read-only");}
 public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException("read-only");}
 public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException("read-only");}
}
