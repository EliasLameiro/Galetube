package io.github.eliaslameiro.galetube.video.web;

import io.github.eliaslameiro.galetube.shared.dto.PageResponse;
import io.github.eliaslameiro.galetube.shared.openapi.ErrorResponses;
import io.github.eliaslameiro.galetube.shared.security.Requester;
import io.github.eliaslameiro.galetube.video.dto.upload.UploadRequest;
import io.github.eliaslameiro.galetube.video.dto.upload.UploadResponse;
import io.github.eliaslameiro.galetube.video.dto.video.CreateVideoRequest;
import io.github.eliaslameiro.galetube.video.dto.video.CreateVideoResponse;
import io.github.eliaslameiro.galetube.video.dto.video.UpdateVideoRequest;
import io.github.eliaslameiro.galetube.video.dto.video.VideoResponse;
import io.github.eliaslameiro.galetube.video.exception.upload.InvalidUploadException;
import io.github.eliaslameiro.galetube.video.exception.upload.VideoFileNotUploadedException;
import io.github.eliaslameiro.galetube.video.exception.upload.VideoNotUploadingException;
import io.github.eliaslameiro.galetube.video.exception.video.VideoAccessDeniedException;
import io.github.eliaslameiro.galetube.video.service.video.VideoService;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;


@RestController
@RequestMapping("/api/videos")
@RequiredArgsConstructor
public class VideoController {

    private final VideoService videoService;

    @ApiResponse(responseCode = "201", description = "Vídeo creado, con la URL de subida")
    @ErrorResponses({HttpStatus.BAD_REQUEST, HttpStatus.UNAUTHORIZED})
    @PostMapping
    public ResponseEntity<CreateVideoResponse> create(@Valid @RequestBody CreateVideoRequest request,
                                                      @AuthenticationPrincipal Requester requester) {

        CreateVideoResponse created = videoService.create(requester, request);

        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.video().id())
                .toUri();

        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    public PageResponse<VideoResponse> list(@ParameterObject @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable){
        return PageResponse.from(videoService.listPublic(pageable));
    }

    @ErrorResponses({HttpStatus.BAD_REQUEST})
    @GetMapping("/search")
    public PageResponse<VideoResponse> search(@RequestParam @NotBlank @Size(max = 100) String q, @ParameterObject @PageableDefault(size = 20) Pageable pageable) {

        return PageResponse.from(videoService.search(q, pageable));
    }
    

    @ErrorResponses({HttpStatus.NOT_FOUND})
    @GetMapping("/{id}")
    public VideoResponse get(@PathVariable UUID id, @AuthenticationPrincipal Requester requester) {
        return videoService.getById(id, requester);
    }

    @ErrorResponses({HttpStatus.UNAUTHORIZED})
    @GetMapping("/mine")
    public PageResponse<VideoResponse> listMine(@ParameterObject @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable,
                                                @AuthenticationPrincipal Requester requester) {
        return PageResponse.from(videoService.listMine(requester.id(), pageable));
    }

    @ErrorResponses({HttpStatus.BAD_REQUEST, HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN, HttpStatus.NOT_FOUND})
    @PatchMapping("/{id}")
    public VideoResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateVideoRequest request, @AuthenticationPrincipal Requester requester) {
        return videoService.update(id, requester, request);
    }

    @ApiResponse(responseCode = "204", description = "Vídeo eliminado")
    @ErrorResponses({HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN, HttpStatus.NOT_FOUND})
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id, @AuthenticationPrincipal Requester requester) {
        videoService.delete(id, requester);

        return ResponseEntity.noContent().build();
    }

    @ErrorResponses({HttpStatus.BAD_REQUEST, HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN, HttpStatus.NOT_FOUND, HttpStatus.CONFLICT})
    @PostMapping("/{id}/upload-url")
    public UploadResponse renewUploadUrl(@PathVariable UUID id, @Valid @RequestBody UploadRequest request,
                                         @AuthenticationPrincipal Requester requester) {
        return videoService.renewUploadUrl(id, requester, request);
    }

    @ErrorResponses({HttpStatus.UNAUTHORIZED, HttpStatus.FORBIDDEN, HttpStatus.NOT_FOUND, HttpStatus.CONFLICT})
    @PostMapping("/{id}/upload-complete")
    public VideoResponse completeUpload(@PathVariable UUID id, @AuthenticationPrincipal Requester requester) {
        return videoService.completeUpload(id, requester);
    }

    @ExceptionHandler(VideoAccessDeniedException.class)
    public ProblemDetail handleVideoAccessDeniedException(VideoAccessDeniedException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, e.getMessage());
    }

    @ExceptionHandler(InvalidUploadException.class)
    public ProblemDetail handleInvalidUploadException(InvalidUploadException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
    }

    @ExceptionHandler({VideoNotUploadingException.class, VideoFileNotUploadedException.class})
    public ProblemDetail handleUploadStateConflict(RuntimeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
    }
}
