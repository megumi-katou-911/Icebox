package com.feng.icebox;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;

/**
 * Tiny cache-file provider for the AI naming camera intent.
 * It avoids exposing a file:// URI on Android 7+ without adding AndroidX.
 */
public class CameraFileProvider extends ContentProvider {
    public static final String AUTHORITY = "com.feng.icebox.camera";
    public static final String FILE_NAME = "ai-name-camera.jpg";

    public static File fileFor(Context context) {
        return new File(context.getCacheDir(), FILE_NAME);
    }

    public static Uri uriFor(Context context) {
        return Uri.parse("content://" + AUTHORITY + "/" + FILE_NAME);
    }

    @Override
    public boolean onCreate() {
        return true;
    }

    @Override
    public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        Context context = getContext();
        if (context == null) throw new FileNotFoundException("no context");
        File file = fileFor(context);
        if (!file.exists()) {
            try {
                file.createNewFile();
            } catch (IOException error) {
                throw new FileNotFoundException(error.getMessage());
            }
        }
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.parseMode(mode));
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection,
                        String[] selectionArgs, String sortOrder) {
        MatrixCursor cursor = new MatrixCursor(new String[]{
                OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE
        });
        long size = 0;
        Context context = getContext();
        if (context != null) size = fileFor(context).length();
        cursor.addRow(new Object[]{FILE_NAME, size});
        return cursor;
    }

    @Override
    public String getType(Uri uri) {
        return "image/jpeg";
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        return 0;
    }
}
