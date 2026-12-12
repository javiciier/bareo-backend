/*
 * Copyright (c) 2026 Bareo. All rights reserved.
 *
 * This software is the proprietary and confidential property of the author.
 * Unauthorized copying, distribution, or use is strictly prohibited.
 */
package com.corusoft.bareo.bareobackend.testing.integration.beans;

import java.io.ByteArrayInputStream;
import java.io.IOException;

import com.corusoft.bareo.bareobackend.infrastructure.thirdparty.firebase.FirebaseConfiguration;
import com.corusoft.bareo.bareobackend.testing.config.annotation.unit.ServiceUnitTest;
import com.corusoft.bareo.bareobackend.testing.dataset.mocking.firebase.FirebaseAppMock;
import com.corusoft.bareo.bareobackend.testing.dataset.mocking.firebase.FirebaseAuthMock;
import com.corusoft.bareo.bareobackend.testing.dataset.mocking.firebase.FirebaseStorageClientMock;
import com.corusoft.bareo.bareobackend.testing.dataset.mocking.firebase.FirestoreMock;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.firestore.Firestore;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.cloud.StorageClient;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

@ServiceUnitTest
public class FirebaseConfigurationUnitTest {
    private static final String APP_NAME = "Bareo_TEST";

    private ResourceLoader resourceLoaderMock;
    private Resource resourceMock;
    private GoogleCredentials googleCredentialsMock;

    private FirebaseConfiguration firebaseConfiguration;
    private FirebaseApp firebaseAppMock;
    private FirebaseAuth firebaseAuthMock;
    private Firestore firestoreMock;
    private StorageClient storageClientMock;

    @BeforeEach
    void setupMocks() {
        firebaseAppMock = FirebaseAppMock.initializeMock();
        firebaseAuthMock = FirebaseAuthMock.initializeMock();
        firestoreMock = FirestoreMock.initializeMock();
        storageClientMock = FirebaseStorageClientMock.initializeMock();

        resourceLoaderMock = mock(ResourceLoader.class);
        resourceMock = mock(Resource.class);
        googleCredentialsMock = mock(GoogleCredentials.class);

        firebaseConfiguration = spy(new FirebaseConfiguration(resourceLoaderMock));
        ReflectionTestUtils.setField(firebaseConfiguration, "APPLICATION_NAME", APP_NAME);
    }

    @AfterEach
    public void resetMocks() {
        reset(resourceLoaderMock);
        reset(resourceMock);

        FirebaseAppMock.resetMock();
        FirebaseAuthMock.resetMock();
        FirestoreMock.resetMock();
        FirebaseStorageClientMock.resetMock();
    }

    @Test
    void when_initializeFirebaseApp_then_firebaseApp_beanExists() throws IOException {
        // Arrange
        when(resourceLoaderMock.getResource(anyString())).thenReturn(resourceMock);
        when(resourceMock.exists()).thenReturn(true);
        when(resourceMock.getInputStream()).thenReturn(new ByteArrayInputStream("{}".getBytes()));
        doReturn(googleCredentialsMock).when(firebaseConfiguration).getGoogleCredentials();

        firebaseAppMock = FirebaseAppMock.mockFirebaseApp(APP_NAME);
        firebaseAuthMock = FirebaseAppMock.mockGetFirebaseAuthInstance();
        firestoreMock = FirebaseAppMock.mockGetFirestoreInstance();
        storageClientMock = FirebaseAppMock.mockGetStorageInstance();

        // Act
        FirebaseApp firebaseAppBean = firebaseConfiguration.firebaseApp();

        // Assert
        assertSame(firebaseAppMock, firebaseAppBean, "FirebaseApp bean is not registered");
    }

    @Test
    void when_initializeFirebaseApp_then_firebaseAuth_beanExists() throws IOException {
        // Arrange
        firebaseAuthMock = FirebaseAppMock.mockGetFirebaseAuthInstance();

        // Act
        FirebaseAuth firebaseAuthBean = firebaseConfiguration.firebaseAuth(firebaseAppMock);

        // Assert
        assertSame(firebaseAuthMock, firebaseAuthBean, "FirebaseAuth bean is not registered");
    }

    @Test
    void when_initializeFirebaseApp_then_firestore_beanExists() throws IOException {
        // Arrange
        firestoreMock = FirebaseAppMock.mockGetFirestoreInstance();

        // Act
        Firestore firestoreBean = firebaseConfiguration.firestore(firebaseAppMock);

        // Assert
        assertSame(firestoreMock, firestoreBean, "Firestore bean is not registered");
    }

    @Test
    void when_initializeFirebaseApp_then_storageClient_beanExists() throws IOException {
        // Arrange
        storageClientMock = FirebaseAppMock.mockGetStorageInstance();

        // Act
        StorageClient storageClientBean = firebaseConfiguration.storageClient(firebaseAppMock);

        // Assert
        assertSame(storageClientMock, storageClientBean, "StorageClient bean is not registered");
    }

    @Test
    void when_initializeApp_credentialsFileNotFound_then_fail() {
        // Arrange
        when(resourceLoaderMock.getResource(anyString())).thenReturn(resourceMock);
        when(resourceMock.exists()).thenReturn(false);

        // Assert
        assertThrows(
                RuntimeException.class,
                () -> firebaseConfiguration.firebaseApp(),
                "Should fail to initialize FirebaseApp");
    }

    @Test
    void when_initializeApp_errorReadingCredentials_then_fail() throws IOException {
        // Arrange
        when(resourceLoaderMock.getResource(anyString())).thenReturn(resourceMock);
        when(resourceMock.exists()).thenReturn(true);
        when(resourceMock.getInputStream()).thenThrow(new IOException("Simulated read error"));
        doThrow(new IOException("Mocked IOException")).when(resourceMock).getInputStream();

        // Assert
        assertThrows(
                RuntimeException.class,
                () -> firebaseConfiguration.firebaseApp(),
                "Should fail to initialize FirebaseApp");
    }

    @Test
    void when_initializeApp_firebaseAppAlreadyExists_then_returnExistingApp() throws IOException {
        // Arrange
        firebaseAppMock = FirebaseAppMock.mockFirebaseApp(APP_NAME);
        FirebaseAppMock.mockGetApps();

        // Act
        FirebaseApp firebaseAppBean = firebaseConfiguration.firebaseApp();

        // assert
        assertSame(firebaseAppMock, firebaseAppBean, "FirebaseApp should be the same");
    }
}
