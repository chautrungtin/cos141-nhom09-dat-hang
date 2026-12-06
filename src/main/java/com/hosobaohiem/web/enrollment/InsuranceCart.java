package com.hosobaohiem.web.enrollment;

import com.hosobaohiem.web.enrollment.EnrollmentModels.*;
import java.util.*;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.SessionScope;

@Component
@SessionScope
public class InsuranceCart {
  private final LinkedHashMap<String, Selection> selections = new LinkedHashMap<>();
  private Quote quote;
  private Application draft;

  public synchronized Application draft() {
    return draft;
  }

  public synchronized void clearDraft() {
    draft = null;
    quote = null;
  }

  public synchronized void draft(Application value) {
    if (!Objects.equals(draft, value)) quote = null;
    draft = value;
  }

  public synchronized List<Selection> items() {
    return List.copyOf(selections.values());
  }

  public synchronized Quote quote() {
    return quote;
  }

  public synchronized void quote(Quote value) {
    quote = value;
    draft = value.application();
  }

  public synchronized void set(Selection s) {
    selections.put(s.productCode(), s);
    quote = null;
  }

  public synchronized void remove(String code) {
    selections.remove(code);
    quote = null;
  }

  public synchronized void clearAfterCommit(String quoteId) {
    if (quote != null && quote.id().equals(quoteId)) {
      selections.clear();
      quote = null;
      draft = null;
    }
  }
}
