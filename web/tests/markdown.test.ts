import { describe, expect, it } from 'vitest';
import { renderMarkdown } from '../src/lib/markdown';
import { readHashQuery, hashWithQuery } from '../src/lib/hashQuery';

describe('renderMarkdown', () => {
  it('escapes HTML', () => {
    expect(renderMarkdown('<img src=x onerror=alert(1)>')).toBe('<p>&lt;img src=x onerror=alert(1)&gt;</p>');
  });

  it('supports bold, code and lists', () => {
    expect(renderMarkdown('**Fan** replaced, `MX-4` paste\n- cleaned\n- tested')).toBe(
      '<p><strong>Fan</strong> replaced, <code>MX-4</code> paste</p><ul><li>cleaned</li><li>tested</li></ul>');
  });

  it('keeps line breaks inside a paragraph', () => {
    expect(renderMarkdown('line one\nline two')).toBe('<p>line one<br>line two</p>');
  });
});

describe('hash query', () => {
  it('reads and builds the query part of a hash route', () => {
    expect(readHashQuery('#/orders?status=NEW&page=2').get('status')).toBe('NEW');
    expect(hashWithQuery('/orders', { status: 'NEW', kind: '', page: 0 })).toBe('#/orders?status=NEW&page=0');
  });
});
