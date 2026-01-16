package com.ai.SpringAiDemo;

import org.springframework.ai.image.ImagePrompt;
import org.springframework.ai.image.ImageResponse;
import org.springframework.ai.openai.OpenAiImageModel;
import org.springframework.ai.openai.OpenAiImageOptions;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class ImageService {

    private final OpenAiImageModel openAiImageModel;

    public ImageService(OpenAiImageModel openAiImageModel) {
        this.openAiImageModel = openAiImageModel;
    }

    public List<String> generateImages(String prompt, int count, int width, int height) {

        // DALL·E 3 constraints
        count = Math.min(count, 3); // max 3 images

        if (!((width == 1024 && height == 1024) ||
                (width == 1024 && height == 1792) ||
                (width == 1792 && height == 1024))) {

            width = 1024;
            height = 1024;
        }

        List<String> imageUrls = new ArrayList<>();

        for (int i = 0; i < count; i++) {

            ImageResponse imageResponse = openAiImageModel.call(
                    new ImagePrompt(
                            prompt,
                            OpenAiImageOptions.builder()
                                    .model("dall-e-3")
                                    .N(1) // DALL·E 3 supports only 1 image per request
                                    .height(height)
                                    .width(width)
                                    .build()
                    )
            );

            String url = imageResponse.getResult().getOutput().getUrl();
            imageUrls.add(url);
        }

        return imageUrls;
    }
}
