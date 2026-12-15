export function TermoConsentimento() {
  return (
    <div className="termo" tabIndex={0} aria-label="Termo de consentimento para tratamento de dados (LGPD)">
      <strong>Termo de consentimento — Lei Geral de Proteção de Dados (Lei nº 13.709/2018)</strong>
      <p>Ao aceitar, você autoriza a nutrIA a tratar os seus dados pessoais e de saúde exclusivamente para o seu acompanhamento nutricional:</p>
      <ul>
        <li>Dados de identificação e contato (nome, CPF, e-mail e telefone).</li>
        <li>Dados de saúde informados por você: medidas corporais, peso, altura, rotina, restrições alimentares e fotos de acompanhamento.</li>
        <li>As informações ficam visíveis apenas para você e para a nutricionista responsável pelo seu acompanhamento.</li>
        <li>As fotos são guardadas em área protegida, sem metadados de localização, e nunca são publicadas.</li>
        <li>Os indicadores corporais calculados automaticamente (IMC e relação cintura/altura) são ilustrativos e não constituem diagnóstico clínico.</li>
        <li>Você pode pedir acesso, correção ou exclusão dos seus dados e revogar este consentimento a qualquer momento, falando com a sua nutricionista.</li>
      </ul>
    </div>
  );
}
