package views.clients

import base.SpecBase
import controllers.actions.FakeAgentIdentifierAction
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import play.api.Application
import play.api.i18n.{Lang, Messages, MessagesApi, MessagesImpl}
import play.api.test.FakeRequest
import uk.gov.hmrc.govukfrontend.views.Aliases.SummaryList
import viewmodels.checkAnswers.AddOrChangeClientReferenceSummary
import views.html.manageClient.ConfirmClientReferenceView


class DeleteClientReferenceViewSpec extends SpecBase {

  private def agentApplication =
    applicationBuilder(identifier = classOf[FakeAgentIdentifierAction]).build()

  val application: Application         = agentApplication
  val view: ConfirmClientReferenceView = application.injector.instanceOf[ConfirmClientReferenceView]

  implicit val messagesApi: MessagesApi = application.injector.instanceOf[MessagesApi]
  implicit val messages: Messages       = MessagesImpl(Lang.defaultLang, messagesApi)

  implicit val request: FakeRequest[_] = FakeRequest()

  val updatedRef = "updatedRef"

  val list = SummaryListViewModel(
    rows = Seq(AddOrChangeClientReferenceSummary.row(updatedRef))
  )

  def render(list: SummaryList): Document =
    Jsoup.parse(view(list)(request, messages).toString)

  "AddOrChangeClientView" - {

    "render the page title" in {
      val doc = render(list)

      doc.title() must include(messages("confirmClientReference.title"))
    }

    "render the heading" in {
      val doc = render(list)

      doc.select("h1").text() must include(messages("confirmClientReference.heading"))
    }

    "render the summary list heading" in {
      val doc = render(list)

      doc.text() must include(messages("confirmClientReference.clientRef"))
    }

    "render the summary list input value" in {
      val doc = render(list)

      doc.text() must include(updatedRef)
    }

    "render the summary list edit" in {
      val doc = render(list)

      doc.text() must include(messages("site.edit"))
    }

    "render the confirm button" in {
      val doc = render(list)

      doc.text() must include(messages("site.confirm"))
    }
  }
}
