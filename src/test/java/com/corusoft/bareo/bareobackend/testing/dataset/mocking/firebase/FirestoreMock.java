/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.bareobackend.testing.dataset.mocking.firebase;

import com.google.cloud.firestore.Firestore;
import com.google.firebase.FirebaseApp;
import com.google.firebase.cloud.FirestoreClient;

import org.mockito.MockedStatic;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.reset;

public class FirestoreMock {

    private static Firestore firestoreMock;
    private static MockedStatic<FirestoreClient> firestoreClientStaticMock;

    public static Firestore initializeMock() {
        closeMock();

        firestoreMock = mock(Firestore.class);
        firestoreClientStaticMock = mockStatic(FirestoreClient.class);

        return firestoreMock;
    }

    public static Firestore mockGetInstance(FirebaseApp firebaseApp) {
        firestoreClientStaticMock.when(FirestoreClient::getFirestore).thenReturn(firestoreMock);
        firestoreClientStaticMock
                .when(() -> FirestoreClient.getFirestore(firebaseApp))
                .thenReturn(firestoreMock);

        return firestoreMock;
    }

    public static void resetMock() {
        if (firestoreMock != null) {
            reset(firestoreMock);
        }
        if (firestoreClientStaticMock != null) {
            firestoreClientStaticMock.reset();
        }
    }

    public static void closeMock() {
        if (firestoreClientStaticMock != null) {
            firestoreClientStaticMock.close();
            firestoreClientStaticMock = null;
        }
        firestoreMock = null;
    }
}
