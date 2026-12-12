/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.bareobackend.testing.dataset.mocking.firebase;

import com.google.firebase.FirebaseApp;
import com.google.firebase.cloud.StorageClient;

import org.mockito.MockedStatic;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.reset;

public class FirebaseStorageClientMock {

    private static StorageClient storageClientMock;
    private static MockedStatic<StorageClient> storageStaticMock;

    public static StorageClient initializeMock() {
        closeMock();

        storageClientMock = mock(StorageClient.class);
        storageStaticMock = mockStatic(StorageClient.class);

        return storageClientMock;
    }

    public static void resetMock() {
        if (storageClientMock != null) {
            reset(storageClientMock);
        }
        if (storageStaticMock != null) {
            storageStaticMock.reset();
        }
    }

    public static void closeMock() {
        if (storageStaticMock != null) {
            storageStaticMock.close();
            storageStaticMock = null;
        }
        storageClientMock = null;
    }

    public static StorageClient mockGetInstance(FirebaseApp firebaseApp) {
        storageStaticMock.when(StorageClient::getInstance).thenReturn(storageClientMock);
        storageStaticMock.when(() -> StorageClient.getInstance(firebaseApp)).thenReturn(storageClientMock);

        return storageClientMock;
    }
}
