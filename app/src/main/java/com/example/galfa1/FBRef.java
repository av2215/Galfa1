package com.example.galfa1;

import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;

public class FBRef {
    public static FirebaseFirestore FBFS = FirebaseFirestore.getInstance();
    public static CollectionReference refImageStamp = FBFS.collection("images");
    public static CollectionReference refImageFull = FBFS.collection("imageFull");
    public static CollectionReference refImageGallery = FBFS.collection("imageGallery");
    public static CollectionReference refLocations = FBFS.collection("locationData");

}