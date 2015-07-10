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
package com.suntek.rcs.ui.common.mms;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.Drawable;
import android.os.RemoteException;
import android.text.TextUtils;
import android.util.Base64;
import android.widget.ImageView;

import com.suntek.mway.rcs.client.aidl.constant.Parameter;
import com.suntek.mway.rcs.client.aidl.service.callback.IGroupChatCallback;
import com.suntek.mway.rcs.client.aidl.plugin.entity.profile.Avatar;
import com.suntek.mway.rcs.client.api.exception.ServiceDisconnectedException;
import com.suntek.mway.rcs.client.api.groupchat.GroupChatCallback;
import com.suntek.mway.rcs.client.api.groupchat.GroupChatApi;

import java.lang.ref.SoftReference;
import java.util.HashMap;

public class GroupMemberPhotoCache {
    private final static int IMAGE_PIXEL = 120;
    private HashMap<String, SoftReference<Bitmap>> mImageCache;

    private static GroupMemberPhotoCache sInstance;

    private GroupMemberPhotoCache() {
        mImageCache = new HashMap<String, SoftReference<Bitmap>>();
    }

    public static void loadGroupMemberPhoto(final Context context, long rcsGroupId, String addr,
            final ImageView mAvatar,final Drawable sDefaultContactImage) {
        getInstance().loadGroupMemberPhoto(rcsGroupId,
                addr, new GroupMemberPhotoCache.ImageCallback() {

            @Override
            public void loadImageCallback(Bitmap bitmap) {
                if ( bitmap != null) {
                    mAvatar.setImageBitmap(bitmap);
                } else {
                    mAvatar.setImageDrawable(sDefaultContactImage);
                }
            }
        });
    }

    public static GroupMemberPhotoCache getInstance() {
        if (sInstance == null) {
            sInstance = new GroupMemberPhotoCache();
        }
        return sInstance;
    }

    public synchronized void loadGroupMemberPhoto(final long groupId, final String number,
            final ImageCallback callback) {
        if (TextUtils.isEmpty(number)) {
            callback.loadImageCallback(null);
            return;
        }

        if (mImageCache.containsKey(number)) {
            SoftReference<Bitmap> softReference = mImageCache.get(number);
            Bitmap bitmap = softReference.get();
            if (bitmap != null) {
                callback.loadImageCallback(bitmap);
                return;
            } else {
                mImageCache.remove(number);
            }
        }
        try {
            GroupChatApi.getInstance().getMemberAvatar(groupId, number, IMAGE_PIXEL,
                    new GroupChatCallback() {

                        @Override
                        public void onUpdateAvatar(Avatar avatar, int resultCode,
                                String resultDesc) throws RemoteException {
                            if (avatar != null) {
                                String str = avatar.getImgBase64Str();
                                if (str != null) {
                                    byte[] imageByte = Base64.decode(str, Base64.DEFAULT);
                                    Bitmap bitmap = BitmapFactory.decodeByteArray(imageByte, 0,
                                            imageByte.length);
                                    callback.loadImageCallback(bitmap);
                                }
                            }
                        }
                    });
        } catch (ServiceDisconnectedException e) {
            e.printStackTrace();
        } catch (RemoteException e) {
            e.printStackTrace();
        }
    }

    public interface ImageCallback {
        public void loadImageCallback(Bitmap bitmap);
    }

}
