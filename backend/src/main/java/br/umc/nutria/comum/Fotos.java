package br.umc.nutria.comum;

import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

public final class Fotos {

    private Fotos() {
    }

    public static ResponseEntity<Resource> responder(Resource foto) {
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_JPEG)
                .cacheControl(CacheControl.noStore().cachePrivate())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().filename("foto.jpg").build().toString())
                .header("Cross-Origin-Resource-Policy", "same-origin")
                .body(foto);
    }
}
