package ru.yandex.practicum.controller;

import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.NotEmpty;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.yandex.practicum.service.HmacService;

import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;

@RestController
@RequiredArgsConstructor
@RequestMapping(consumes = APPLICATION_JSON_VALUE, produces = APPLICATION_JSON_VALUE)
class HmacController {
    private final HmacService service;

    @PostMapping("/sign")
    SignResponse sign(@Valid @RequestBody SignRequest request) {
        return new SignResponse(service.sign(request.msg()));
    }

    @PostMapping("/verify")
    VerifyResponse verify(@Valid @RequestBody VerifyRequest request, HttpServletRequest http) {
        boolean ok = service.verify(request.msg(), request.signature());
        http.setAttribute(RequestLoggingFilter.VERIFIED, ok);
        return new VerifyResponse(ok);
    }

    record SignRequest(@NotEmpty String msg) {}
    record VerifyRequest(@NotEmpty String msg, @NotEmpty String signature) {}
    record SignResponse(String signature) {}
    record VerifyResponse(boolean ok) {}
}
