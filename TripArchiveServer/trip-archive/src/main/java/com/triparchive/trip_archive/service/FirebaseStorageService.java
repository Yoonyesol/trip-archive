package com.triparchive.trip_archive.service;
import com.google.cloud.storage.Acl;
import com.google.cloud.storage.Blob;
import com.google.cloud.storage.Bucket;
import com.google.firebase.cloud.StorageClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.UUID;

@Service
public class FirebaseStorageService {

    @Value("${app.firebase.bucket}")
    private String bucketName;

    public String uploadFile(MultipartFile file) throws IOException {
        // 1. 파일명 중복 방지를 위해 UUID 사용
        String originalFilename = file.getOriginalFilename();
        String extension = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        }
        String fileName = UUID.randomUUID().toString() + extension;

        // 2. 파이어베이스 버킷 가져오기
        Bucket bucket = StorageClient.getInstance().bucket(bucketName);

        // 3. 파일 업로드 (InputStream 사용) 및 공개 권한 설정
        InputStream content = new ByteArrayInputStream(file.getBytes());
        Blob blob = bucket.create(fileName, content, file.getContentType());
        
        // ACL을 사용하여 파일을 공개(Public Read)로 설정
        blob.createAcl(Acl.of(Acl.User.ofAllUsers(), Acl.Role.READER));

        // 4. 공개 접근 가능한 URL 생성 (중요!)
        // 파이어베이스 스토리지의 기본 URL 패턴을 사용
        return String.format("https://firebasestorage.googleapis.com/v0/b/%s/o/%s?alt=media", bucketName, fileName);
    }

    public void deleteFile(String fileUrl) {
        if (fileUrl == null || fileUrl.isEmpty()) {
            return;
        }

        try {
            // URL에서 파일명 추출
            String bucketUrl = String.format("https://firebasestorage.googleapis.com/v0/b/%s/o/", bucketName);
            if (fileUrl.startsWith(bucketUrl)) {
                String fileName = fileUrl.substring(bucketUrl.length());
                // query param 제거 (?alt=media)
                if (fileName.contains("?")) {
                    fileName = fileName.substring(0, fileName.indexOf("?"));
                }
                
                Bucket bucket = StorageClient.getInstance().bucket(bucketName);
                Blob blob = bucket.get(fileName);
                if (blob != null) {
                    blob.delete();
                }
            }
        } catch (Exception e) {
            // 삭제 실패 시 로그만 남기고 진행 (DB 업데이트는 계속 진행하기 위함)
            e.printStackTrace();
        }
    }
}