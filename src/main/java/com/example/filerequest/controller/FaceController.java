package com.example.filerequest.controller;
import com.example.filerequest.config.AuthInterceptor;
import com.example.filerequest.dto.FaceEnrollRequest;
import com.example.filerequest.dto.FaceIdentifyRequest;
import com.example.filerequest.dto.FacePreAuthResponse;
import com.example.filerequest.dto.FaceStatusResponse;
import com.example.filerequest.dto.FaceVerifyRequest;
import com.example.filerequest.dto.LoginResponse;
import com.example.filerequest.face.FaceLoginService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/face")
public class FaceController {
    private final FaceLoginService faceService;

    public FaceController(FaceLoginService faceService) {
        this.faceService = faceService;
    }

    /** Authenticated. */
    @GetMapping("/enroll")
    public FaceStatusResponse status(@RequestAttribute(AuthInterceptor.USER_ATTRIBUTE) String username) {
        return faceService.status(username);
    }

    /** Authenticated. */
    @PostMapping("/enroll")
    public FaceStatusResponse enroll(@RequestAttribute(AuthInterceptor.USER_ATTRIBUTE) String username,
                                     @Valid @RequestBody FaceEnrollRequest request) {
        return faceService.enroll(username, request.descriptors());
    }

    /** Authenticated. */
    @DeleteMapping("/enroll")
    public void remove(@RequestAttribute(AuthInterceptor.USER_ATTRIBUTE) String username) {
        faceService.remove(username);
    }

    /** Public, rate limited. Returns only a short-lived pre-auth token. */
    @PostMapping("/identify")
    public FacePreAuthResponse identify(@Valid @RequestBody FaceIdentifyRequest request, HttpServletRequest http) {
        return new FacePreAuthResponse(faceService.identify(request.descriptor(), http.getRemoteAddr()));
    }

    /** Public, rate limited. Same response as /api/auth/login. */
    @PostMapping("/verify-passphrase")
    public LoginResponse verifyPassphrase(@Valid @RequestBody FaceVerifyRequest request, HttpServletRequest http) {
        return faceService.verifyPassphrase(request.preAuthToken(), request.passphrase(), http.getRemoteAddr());
    }
}
