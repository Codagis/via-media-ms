<#--
  Página de erro do Keycloak (link de ativação expirado ou já usado, pedido inválido...). Baseada no error.ftl do
  tema base (Keycloak 26.6), que o keycloak.v2 não redesenha: mesma lógica, com o ícone, o texto e o botão no
  estilo das outras páginas. Ao atualizar o Keycloak, comparar com o error.ftl novo do base.
-->
<#import "template.ftl" as layout>
<#import "vm-status.ftl" as vm>
<@layout.registrationLayout displayMessage=false; section>
    <#if section = "header">
        ${kcSanitize(msg("errorTitle"))?no_esc}
    <#elseif section = "form">
        <div id="kc-error-message" class="vm-status">
            <@vm.text tone="error">${kcSanitize(message.summary)?no_esc}</@vm.text>
            <#if traceId??>
                <p class="vm-status-note" id="traceId">${msg("traceIdSupportMessage", traceId)}</p>
            </#if>
            <#if skipLink??>
            <#else>
                <#if client?? && client.baseUrl?has_content>
                    <@vm.actions>
                        <@vm.link id="backToApplication" href=client.baseUrl label=msg("vmBackToApplication") primary=false/>
                    </@vm.actions>
                </#if>
            </#if>
        </div>
    </#if>
</@layout.registrationLayout>
