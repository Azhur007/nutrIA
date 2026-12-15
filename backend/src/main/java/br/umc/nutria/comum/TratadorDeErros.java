package br.umc.nutria.comum;

import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class TratadorDeErros {

    private static final Logger log = LoggerFactory.getLogger(TratadorDeErros.class);

    @ExceptionHandler(ApiException.class)
    ResponseEntity<ErroResponse> api(ApiException e) {
        return responder(e.getStatus().value(), e.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErroResponse> validacao(MethodArgumentNotValidException e) {
        Map<String, String> campos = new LinkedHashMap<>();
        for (FieldError erro : e.getBindingResult().getFieldErrors()) {
            campos.putIfAbsent(erro.getField(), erro.getDefaultMessage());
        }
        return ResponseEntity.badRequest().body(new ErroResponse(400, "Verifique os campos informados.", campos));
    }

    @ExceptionHandler({HandlerMethodValidationException.class, HttpMessageNotReadableException.class,
            MissingServletRequestParameterException.class, MissingServletRequestPartException.class,
            MethodArgumentTypeMismatchException.class})
    ResponseEntity<ErroResponse> requisicaoInvalida(Exception e) {
        return responder(400, "Requisição inválida.");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ResponseEntity<ErroResponse> arquivoGrande(MaxUploadSizeExceededException e) {
        return responder(413, "Arquivo maior que o permitido (10 MB por foto).");
    }

    @ExceptionHandler(MultipartException.class)
    ResponseEntity<ErroResponse> multipart(MultipartException e) {
        return responder(400, "Envio de arquivo inválido.");
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    ResponseEntity<ErroResponse> tipoNaoSuportado(HttpMediaTypeNotSupportedException e) {
        return responder(415, "Tipo de conteúdo não suportado.");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ErroResponse> metodo(HttpRequestMethodNotSupportedException e) {
        return responder(405, "Método não permitido.");
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ErroResponse> naoEncontrado(NoResourceFoundException e) {
        return responder(404, "Recurso não encontrado.");
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ErroResponse> negado(AccessDeniedException e) {
        return responder(403, "Acesso negado.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ErroResponse> integridade(DataIntegrityViolationException e) {
        log.warn("Violação de integridade de dados: {}", e.getMostSpecificCause().getClass().getSimpleName());
        return responder(409, "Os dados informados conflitam com registros existentes.");
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ErroResponse> inesperado(Exception e) {
        log.error("Erro inesperado", e);
        return responder(500, "Não foi possível concluir a operação. Tente novamente.");
    }

    private static ResponseEntity<ErroResponse> responder(int status, String mensagem) {
        return ResponseEntity.status(HttpStatus.valueOf(status)).body(ErroResponse.de(status, mensagem));
    }
}
