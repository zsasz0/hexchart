package modules.analysis.application;

import modules.analysis.domain.AnalysisResult;
import modules.analysis.domain.ArchitectureStyle;
import modules.analysis.domain.EdgeKind;
import modules.analysis.domain.RawProjectInput;
import modules.analysis.domain.RawProjectInput.RawSourceUnit;
import modules.analysis.domain.SourceLoadResult;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ArchitectureAnalysisServiceTest {

    @Test
    void classifies_two_hexagons_and_cross_module_acl_link() {
        RawProjectInput input = new RawProjectInput("demo", false, List.of(
                new RawSourceUnit("", "UserPort.java",
                        "package com.ex.modules.user.in_ports; public interface GetUserPort { String getUser(String id); }"),
                new RawSourceUnit("", "UserService.java",
                        "package com.ex.modules.user.application; import com.ex.modules.user.in_ports.GetUserPort; "
                                + "public class UserService implements GetUserPort { public String getUser(String id) { return id; } }"),
                new RawSourceUnit("", "UserRefPort.java",
                        "package com.ex.modules.payment.out_ports; public interface UserReferencePort { boolean exists(String id); }"),
                new RawSourceUnit("", "PaymentService.java",
                        "package com.ex.modules.payment.application; import com.ex.modules.payment.out_ports.UserReferencePort; "
                                + "public class PaymentService { UserReferencePort ref; }"),
                new RawSourceUnit("", "UserAclAdapter.java",
                        "package com.ex.modules.payment.adapters.outbound.useracl; "
                                + "import com.ex.modules.payment.out_ports.UserReferencePort; "
                                + "import com.ex.modules.user.in_ports.GetUserPort; "
                                + "public class UserAclAdapter implements UserReferencePort { public boolean exists(String id) { return true; } }")
        ));

        ArchitectureAnalysisService service = new ArchitectureAnalysisService(
                path -> new SourceLoadResult.Loaded(input),
                new JavaSourceParser(),
                new LinkResolver(),
                new FlowTracer()
        );

        AnalysisResult result = service.analyze("/demo");
        AnalysisResult.Analyzed analyzed = assertInstanceOf(AnalysisResult.Analyzed.class, result);
        assertEquals(ArchitectureStyle.MODULAR_MONOLITH, analyzed.snapshot().style());
        assertEquals(2, analyzed.snapshot().hexagons().size());
        assertTrue(analyzed.snapshot().edges().stream().anyMatch(e -> e.kind() == EdgeKind.CROSS));
    }
}
