package com.example.videoshort_firebase;

import com.cloudinary.Cloudinary;

import java.util.HashMap;
import java.util.Map;

public class CloudinaryUtils {

    public static Cloudinary getCloudinary() {
        Map config = new HashMap();
        config.put("cloud_name", "dvi8wipvt");
        config.put("api_key", "823573561444573");
        config.put("api_secret", "f4nbie-G_9aSG6W-6dcC5dm3jio");
        return new Cloudinary(config);
    }
}