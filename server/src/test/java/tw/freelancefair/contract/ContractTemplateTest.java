package tw.freelancefair.contract;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import tw.freelancefair.application.JobApplication;
import tw.freelancefair.job.IpOwnership;
import tw.freelancefair.job.Job;
import tw.freelancefair.job.JobCategory;
import tw.freelancefair.user.User;

class ContractTemplateTest {

    private static String render(IpOwnership ip, boolean portfolio) {
        Job job = new Job(new User("a@example.com", "x", "晨光咖啡"), "形象網站", JobCategory.WEB, "三個頁面\r\n含聯絡表單",
                30000, 50000, LocalDate.of(2027, 1, 31), 2, ip, portfolio, List.of("支援手機", "交付原始碼"));
        JobApplication app = new JobApplication(job, new User("b@example.com", "x", "小林設計"), "我可以", 40000, 14);
        return ContractTemplate.render(job, app, LocalDate.of(2026, 12, 24));
    }

    @Test
    void 合約帶入案件條件() {
        assertThat(render(IpOwnership.CLIENT_OWNS, true))
                .contains("晨光咖啡", "小林設計", "形象網站", "三個頁面\n含聯絡表單", "40,000 元", "2027-01-31",
                        "免費修改 2 次", "1. 支援手機", "2. 交付原始碼", "著作財產權歸甲方所有", "可以將成果放入作品集")
                .doesNotContain("\r");
    }

    @Test
    void 權利歸屬與作品集的另一種條件() {
        assertThat(render(IpOwnership.FREELANCER_LICENSES, false)).contains("乙方保留成果的著作權", "不得公開展示成果");
    }

    @Test
    void 第八條以數位簽章簽署_不提模擬憑證() {
        assertThat(render(IpOwnership.CLIENT_OWNS, true)).contains("各自以數位簽章簽署").doesNotContain("模擬");
    }
}
