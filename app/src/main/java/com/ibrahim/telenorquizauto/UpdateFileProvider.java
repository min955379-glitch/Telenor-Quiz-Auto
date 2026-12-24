package com.ibrahim.telenorquizauto;
import android.content.*;import android.database.*;import android.net.Uri;import android.os.ParcelFileDescriptor;import android.provider.OpenableColumns;import java.io.*;
public class UpdateFileProvider extends ContentProvider{
 public boolean onCreate(){return true;}
 private File resolveFile(Uri u)throws FileNotFoundException{
  String name=u==null?null:u.getLastPathSegment();
  if(name==null||name.isEmpty()||name.contains("/")||name.contains(".."))throw new FileNotFoundException("Invalid path");
  File f=new File(new File(getContext().getCacheDir(),"updates"),name);
  if(!f.exists()||!f.isFile())throw new FileNotFoundException(name);
  return f;
 }
 public ParcelFileDescriptor openFile(Uri u,String m)throws FileNotFoundException{
  return ParcelFileDescriptor.open(resolveFile(u),ParcelFileDescriptor.MODE_READ_ONLY);
 }
 public String getType(Uri u){return "application/vnd.android.package-archive";}
 // PackageInstaller on Android 11-15 queries DISPLAY_NAME and SIZE.
 public Cursor query(Uri u,String[] proj,String s,String[] a,String o){
  try{
   File f=resolveFile(u);
   String[] cols=(proj==null||proj.length==0)?new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE}:proj;
   MatrixCursor c=new MatrixCursor(cols,1);
   Object[] row=new Object[cols.length];
   for(int i=0;i<cols.length;i++){
    if(OpenableColumns.DISPLAY_NAME.equals(cols[i]))row[i]=f.getName();
    else if(OpenableColumns.SIZE.equals(cols[i]))row[i]=f.length();
   }
   c.addRow(row);
   return c;
  }catch(Exception e){return null;}
 }
 public Uri insert(Uri u,ContentValues v){return null;}
 public int delete(Uri u,String s,String[] a){return 0;}
 public int update(Uri u,ContentValues v,String s,String[] a){return 0;}
}