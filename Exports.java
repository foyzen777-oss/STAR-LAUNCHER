package star;
import android.content.*;
import android.database.*;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import java.io.*;

/** Only exposes read-only launcher-generated control JSON and empty vanilla pack manifests. */
public final class Exports extends ContentProvider {
    @Override public boolean onCreate(){return true;}
    static File file(Context context,Uri uri){
        String name=uri.getLastPathSegment();
        if(name==null || !name.matches("STAR-[0-9.]+\\.(mrpack|json)"))throw new IllegalArgumentException();
        return new File(context.getFilesDir(),name);
    }
    @Override public String getType(Uri uri){return uri.toString().endsWith(".json")?"application/json":"application/zip";}
    @Override public ParcelFileDescriptor openFile(Uri uri,String mode)throws FileNotFoundException{
        if(!"r".equals(mode))throw new FileNotFoundException();
        return ParcelFileDescriptor.open(file(getContext(),uri),ParcelFileDescriptor.MODE_READ_ONLY);
    }
    @Override public Cursor query(Uri uri,String[] cols,String sel,String[] args,String order){
        File f=file(getContext(),uri);
        if(cols==null)cols=new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE};
        MatrixCursor c=new MatrixCursor(cols);
        MatrixCursor.RowBuilder row=c.newRow();
        for(String col:cols){
            if(col.equals(OpenableColumns.DISPLAY_NAME))row.add(f.getName());
            else if(col.equals(OpenableColumns.SIZE))row.add(f.length());
            else row.add(null);
        }
        return c;
    }
    @Override public Uri insert(Uri u,ContentValues v){throw new UnsupportedOperationException();}
    @Override public int delete(Uri u,String s,String[] a){throw new UnsupportedOperationException();}
    @Override public int update(Uri u,ContentValues v,String s,String[] a){throw new UnsupportedOperationException();}
}
