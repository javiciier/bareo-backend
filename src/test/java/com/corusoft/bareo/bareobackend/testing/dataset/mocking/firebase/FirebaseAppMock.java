/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.bareobackend.testing.dataset.mocking.firebase;

import java.util.List;

import com.google.cloud.firestore.Firestore;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.cloud.StorageClient;

import org.mockito.MockedStatic;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.when;

public class FirebaseAppMock {

    private static FirebaseApp firebaseAppMock;
    private static MockedStatic<FirebaseApp> firebaseAppStaticMock;

    public static FirebaseApp initializeMock() {
        closeMock();

        firebaseAppMock = mock(FirebaseApp.class);
        firebaseAppStaticMock = mockStatic(FirebaseApp.class);

        return firebaseAppMock;
    }

    public static void resetMock() {
        if (firebaseAppMock != null) {
            reset(firebaseAppMock);
        }
        if (firebaseAppStaticMock != null) {
            firebaseAppStaticMock.reset();
        }
    }

    public static void closeMock() {
        if (firebaseAppStaticMock != null) {
            firebaseAppStaticMock.close();
            firebaseAppStaticMock = null;
        }
        firebaseAppMock = null;
    }

    public static FirebaseApp mockFirebaseApp(String name) {
        when(firebaseAppMock.getName()).thenReturn(name);

        firebaseAppStaticMock
                .when(() -> FirebaseApp.initializeApp(any(FirebaseOptions.class)))
                .thenReturn(firebaseAppMock);
        firebaseAppStaticMock
                .when(() -> FirebaseApp.initializeApp(any(FirebaseOptions.class), eq(name)))
                .thenReturn(firebaseAppMock);

        return firebaseAppMock;
    }

    public static FirebaseApp mockGetApps() {
        List<FirebaseApp> firebaseAppListMock = List.of(firebaseAppMock);
        firebaseAppStaticMock.when(FirebaseApp::getApps).thenReturn(firebaseAppListMock);

        return firebaseAppMock;
    }

    public static FirebaseAuth mockGetFirebaseAuthInstance() {
        return FirebaseAuthMock.mockGetInstance(firebaseAppMock);
    }

    public static Firestore mockGetFirestoreInstance() {
        return FirestoreMock.mockGetInstance(firebaseAppMock);
    }

    public static StorageClient mockGetStorageInstance() {
        return FirebaseStorageClientMock.mockGetInstance(firebaseAppMock);
    }
}
