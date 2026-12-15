package br.umc.nutria.comum;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Documented
@Constraint(validatedBy = Cpf.Validador.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface Cpf {

    String message() default "CPF inválido.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    final class Validador implements ConstraintValidator<Cpf, String> {

        @Override
        public boolean isValid(String valor, ConstraintValidatorContext contexto) {
            return valor == null || valido(valor);
        }

        public static boolean valido(String cpf) {
            if (cpf == null || !cpf.matches("^[0-9]{11}$")) {
                return false;
            }
            if (cpf.chars().distinct().count() == 1) {
                return false;
            }
            int[] d = cpf.chars().map(c -> c - '0').toArray();
            return d[9] == digito(d, 9) && d[10] == digito(d, 10);
        }

        private static int digito(int[] d, int tamanho) {
            int soma = 0;
            for (int i = 0; i < tamanho; i++) {
                soma += d[i] * (tamanho + 1 - i);
            }
            int resto = (soma * 10) % 11;
            return resto == 10 ? 0 : resto;
        }
    }
}
