package tw.freelancefair.contract;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import tw.freelancefair.application.JobApplication;
import tw.freelancefair.job.IpOwnership;
import tw.freelancefair.job.Job;
import tw.freelancefair.milestone.EscrowService;

/** 依案件與被選定的應徵產生合約全文（openspec: add-contract-signing） */
final class ContractTemplate {

    private ContractTemplate() {
    }

    static String render(Job job, JobApplication accepted, LocalDate today) {
        StringBuilder sb = new StringBuilder();
        sb.append("接案服務合約\n\n");
        sb.append("甲方（發案方）：").append(job.getClient().getDisplayName()).append('\n');
        sb.append("乙方（接案者）：").append(accepted.getApplicant().getDisplayName()).append('\n');
        sb.append("合約產生日期：").append(today).append("\n\n");

        sb.append("第一條　工作內容\n");
        sb.append("案件名稱：").append(job.getTitle()).append('\n');
        sb.append(job.getDescription()).append("\n\n");

        sb.append("第二條　報酬與付款\n");
        sb.append(String.format(Locale.ROOT, "本案報酬為新臺幣（NT$）%,d 元。", accepted.getQuotedPrice()));
        sb.append("甲方依雙方在平台上設定的里程碑分期存入託管，各期驗收通過後撥付乙方；");
        sb.append("撥款時平台向乙方收取 ").append(EscrowService.FEE_PERCENT).append("% 手續費。\n\n");

        sb.append("第三條　完成期限\n");
        sb.append("乙方應於 ").append(job.getDeadline()).append(" 前完成全部工作。\n\n");

        sb.append("第四條　修改次數\n");
        sb.append("乙方提供免費修改 ").append(job.getRevisionLimit()).append(" 次，超過的部分由雙方另行議價。\n\n");

        sb.append("第五條　驗收標準\n");
        List<String> criteria = job.getAcceptanceCriteria();
        for (int i = 0; i < criteria.size(); i++) {
            sb.append(i + 1).append(". ").append(criteria.get(i)).append('\n');
        }
        sb.append('\n');

        sb.append("第六條　權利歸屬\n");
        sb.append(job.getIpOwnership() == IpOwnership.CLIENT_OWNS
                ? "成果的著作財產權歸甲方所有。\n\n"
                : "乙方保留成果的著作權，並授權甲方使用。\n\n");

        sb.append("第七條　作品集使用\n");
        sb.append(job.isPortfolioAllowed() ? "乙方可以將成果放入作品集公開展示。\n\n" : "乙方不得公開展示成果。\n\n");

        sb.append("第八條　簽署與生效\n");
        sb.append("本合約由雙方各自以模擬自然人憑證簽署，雙方都簽署完成後生效。");
        sb.append("本平台為專題展示，模擬憑證未經憑證管理中心驗證。\n");
        // 統一換行符號，避免瀏覽器文字框把 \r\n 轉成 \n 後雜湊值不同
        return sb.toString().replace("\r\n", "\n").replace('\r', '\n');
    }
}
