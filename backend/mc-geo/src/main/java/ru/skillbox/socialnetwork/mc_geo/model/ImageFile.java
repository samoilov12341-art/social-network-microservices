package ru.skillbox.socialnetwork.mc_geo.model;

import lombok.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImageFile {

    private String fileName;

    private byte[] bytes;

    private String contentType;

    private long size;
}
