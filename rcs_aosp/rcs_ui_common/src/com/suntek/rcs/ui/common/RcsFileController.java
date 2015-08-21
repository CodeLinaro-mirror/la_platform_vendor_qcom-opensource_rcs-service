/*
 * Copyright (c) 2015 pci-suntektech Technologies, Inc.  All Rights Reserved.
 * pci-suntektech Technologies Proprietary and Confidential.
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to
 * deal in the Software without restriction, including without limitation the
 * rights to use, copy, modify, merge, publish, distribute, sublicense, and/or
 * sell copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING
 * FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS
 * IN THE SOFTWARE.
 */

package com.suntek.rcs.ui.common;

import java.io.File;

import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.RemoteException;
import android.provider.DocumentsContract;
import android.provider.MediaStore;

import android.text.TextUtils;

import com.suntek.rcs.ui.common.RcsLog;
import com.suntek.mway.rcs.client.aidl.constant.Constants.MessageConstants;
import com.suntek.mway.rcs.client.api.exception.ServiceDisconnectedException;
import com.suntek.mway.rcs.client.api.message.MessageApi;

public class RcsFileController {

    public static final int FILE_NOT_EXCEEDED_RCS_LIMIT = 0;

    public static final int FILE_EXCEEDED_RCS_LIMIT = 1;

    public static final int FILE_ERROR = 2;

    private static final int BYTE_TRANSFER_TO_KB = 1024;

    /**
     * @param filePath the file patch
     * @param fileType file type image or video
     * @return 0 file not exceed rcs file limit
     * @return 1 file exceed rcs file limit
     * @return 2 file error
     */
    public static int checkFileLegality(String filePath, int fileType) {
        if (TextUtils.isEmpty(filePath)) {
            return FILE_ERROR;
        }
        File file = new File(filePath);
        if (file.exists()) {
            long rcsFileLimit = getRcsTransferFileMaxSize(fileType);
            long fileLength = file.length()/BYTE_TRANSFER_TO_KB;
            RcsLog.d("file limit size:" + fileLength+ "::" + rcsFileLimit);
            if (fileLength > rcsFileLimit) {
                return FILE_EXCEEDED_RCS_LIMIT;
            } else {
                return FILE_NOT_EXCEEDED_RCS_LIMIT;
            }
        } else {
            return FILE_ERROR;
        }

    }

    public static long getFileSizes(Context context, Uri uri) {
        File file = new File(getFilePath(context, uri));
        long length = 0;
        if (file != null && file.exists()) {
            length = file.length();
        }
        return length;
    }

    public static long getRcsTransferFileMaxSize(int fileType) {
        try {
            switch(fileType) {
                case MessageConstants.CONST_MESSAGE_IMAGE:
                    return MessageApi.getInstance().getImageMaxSize();
                case MessageConstants.CONST_MESSAGE_VIDEO:
                case MessageConstants.CONST_MESSAGE_AUDIO:
                    return MessageApi.getInstance().getVideoMaxSize();
                default:
                    return 0;
            }
        } catch (ServiceDisconnectedException exception) {
            exception.printStackTrace();
        } catch (RemoteException e) {
            RcsLog.w(e);
        }
        return 0;
    }

    public static long getRcsTransferFileMaxDuration(int fileType) {
        try {
            switch(fileType) {
                case MessageConstants.CONST_MESSAGE_AUDIO:
                    return MessageApi.getInstance().getAudioMaxDuration();
                case MessageConstants.CONST_MESSAGE_VIDEO:
                    return MessageApi.getInstance().getVideoMaxDuration();
                default:
                    return 0;
            }
        } catch (ServiceDisconnectedException exception) {
            exception.printStackTrace();
        } catch (RemoteException e) {
            RcsLog.w(e);
        }
        return 0;
    }

    /**
     * Get a file path from a Uri. This will get the the path for Storage Access
     * Framework Documents, as well as the _data field for the MediaStore and
     * other file-based ContentProviders.
     *
     * @param context The context.
     * @param uri The Uri to query.
     * @author paulburke
     */
    public static String getFilePath(final Context context, final Uri uri) {

        final boolean isKitKat = Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT;

        // DocumentProvider
        if (isKitKat && DocumentsContract.isDocumentUri(context, uri)) {
            // ExternalStorageProvider
            if (isExternalStorageDocument(uri)) {
                final String docId = DocumentsContract.getDocumentId(uri);
                final String[] split = docId.split(":");
                final String type = split[0];

                if ("primary".equalsIgnoreCase(type)) {
                    return Environment.getExternalStorageDirectory() + "/" + split[1];
                }

                // TODO handle non-primary volumes
            }
            // DownloadsProvider
            else if (isDownloadsDocument(uri)) {

                final String id = DocumentsContract.getDocumentId(uri);
                final Uri contentUri = ContentUris.withAppendedId(
                        Uri.parse("content://downloads/public_downloads"), Long.valueOf(id));

                return getDataColumn(context, contentUri, null, null);
            }
            // MediaProvider
            else if (isMediaDocument(uri)) {
                final String docId = DocumentsContract.getDocumentId(uri);
                final String[] split = docId.split(":");
                final String type = split[0];

                Uri contentUri = null;
                if ("image".equals(type)) {
                    contentUri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
                } else if ("video".equals(type)) {
                    contentUri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI;
                } else if ("audio".equals(type)) {
                    contentUri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
                }

                final String selection = "_id=?";
                final String[] selectionArgs = new String[] {
                    split[1]
                };

                return getDataColumn(context, contentUri, selection, selectionArgs);
            }
        }
        // MediaStore (and general)
        else if ("content".equalsIgnoreCase(uri.getScheme())) {
            return getDataColumn(context, uri, null, null);
        }
        // File
        else if ("file".equalsIgnoreCase(uri.getScheme())) {
            return uri.getPath();
        }

        return null;
    }

    /**
     * Get the value of the data column for this Uri. This is useful for
     * MediaStore Uris, and other file-based ContentProviders.
     *
     * @param context The context.
     * @param uri The Uri to query.
     * @param selection (Optional) Filter used in the query.
     * @param selectionArgs (Optional) Selection arguments used in the query.
     * @return The value of the _data column, which is typically a file path.
     */
    public static String getDataColumn(Context context, Uri uri, String selection,
            String[] selectionArgs) {

        Cursor cursor = null;
        final String column = "_data";
        final String[] projection = {
            column
        };

        try {
            cursor = context.getContentResolver().query(uri, projection, selection, selectionArgs,
                    null);
            if (cursor != null && cursor.moveToFirst()) {
                final int column_index = cursor.getColumnIndexOrThrow(column);
                return cursor.getString(column_index);
            }
        } finally {
            if (cursor != null)
                cursor.close();
        }
        return null;
    }

    /**
     * @param uri The Uri to check.
     * @return Whether the Uri authority is ExternalStorageProvider.
     */
    public static boolean isExternalStorageDocument(Uri uri) {
        return "com.android.externalstorage.documents".equals(uri.getAuthority());
    }

    /**
     * @param uri The Uri to check.
     * @return Whether the Uri authority is DownloadsProvider.
     */
    public static boolean isDownloadsDocument(Uri uri) {
        return "com.android.providers.downloads.documents".equals(uri.getAuthority());
    }

    /**
     * @param uri The Uri to check.
     * @return Whether the Uri authority is MediaProvider.
     */
    public static boolean isMediaDocument(Uri uri) {
        return "com.android.providers.media.documents".equals(uri.getAuthority());
    }
}
