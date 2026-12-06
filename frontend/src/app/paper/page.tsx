import type { Metadata } from "next";
import { Download, ExternalLink } from "lucide-react";

import { PageHeader } from "@/components/layout/page-header";
import { Button } from "@/components/ui/button";

const PDF = "/paper/spamshield-paper.pdf";

export const metadata: Metadata = { title: "Conference paper" };

export default function PaperPage() {
  return (
    <>
      <PageHeader
        eyebrow="Research · Paper"
        title="SpamShield conference paper"
        description="The IEEE conference manuscript: security-aware features, train-only fitting, and threshold tuning for classical SMS spam detection."
      >
        <div className="flex flex-wrap gap-2">
          <Button asChild size="sm">
            <a href={PDF} download>
              <Download className="h-4 w-4" aria-hidden />
              Download PDF
            </a>
          </Button>
          <Button asChild variant="outline" size="sm">
            <a href={PDF} target="_blank" rel="noreferrer">
              <ExternalLink className="h-4 w-4" aria-hidden />
              Open in new tab
            </a>
          </Button>
        </div>
      </PageHeader>

      <div className="overflow-hidden rounded-xl border bg-card">
        <iframe
          src={`${PDF}#view=FitH`}
          title="SpamShield conference paper PDF"
          className="h-[75vh] min-h-[520px] w-full bg-white"
        />
      </div>
      <p className="mt-2 text-xs text-muted-foreground">
        If the preview doesn&apos;t load on your device, use Download PDF above.
      </p>
    </>
  );
}
