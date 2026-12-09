<#--
  Página de aviso do Keycloak («Conta atualizada», «Execute as seguintes ações», e-mail confirmado...). Baseada no
  info.ftl do tema base (Keycloak 26.6), que o keycloak.v2 não redesenha: mesma lógica dos links, com o ícone,
  o texto e o botão no estilo das outras páginas. Ao atualizar o Keycloak, comparar com o info.ftl novo do base.
-->
<#import "template.ftl" as layout>
<#import "vm-status.ftl" as vm>
<@layout.registrationLayout displayMessage=false; section>
    <#if section = "header">
        <#if messageHeader??>
            ${kcSanitize(msg("${messageHeader}"))?no_esc}
        <#else>
            ${message.summary}
        </#if>
    <#elseif section = "form">
    <div id="kc-info-message" class="vm-status">
        <#-- Sem cabeçalho próprio, o título já é o message.summary: não o repete por baixo. Só o aviso de
             conclusão leva ícone (✓); o pedido de ações já se explica pelo título e pela lista. -->
        <#if messageHeader??>
            <@vm.text tone=requiredActions???then("", "ok")>${message.summary}</@vm.text>
        </#if>
        <#if requiredActions??>
            <#list requiredActions>
                <ul class="vm-status-list">
                    <#items as reqActionItem><li>${kcSanitize(msg("requiredAction.${reqActionItem}"))?no_esc}</li></#items>
                </ul>
            </#list>
        </#if>
        <#if skipLink??>
        <#else>
            <@vm.actions>
                <#if pageRedirectUri?has_content>
                    <@vm.link href=pageRedirectUri label=msg("vmBackToApplication")/>
                <#elseif actionUri?has_content>
                    <@vm.link href=actionUri label=msg("vmProceedWithAction")/>
                <#elseif (client.baseUrl)?has_content>
                    <@vm.link href=client.baseUrl label=msg("vmBackToApplication")/>
                </#if>
            </@vm.actions>
        </#if>
    </div>
    </#if>
</@layout.registrationLayout>
